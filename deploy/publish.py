"""从本机 YAML 配置文件读取 deploy 段并通过 SSH_ASKPASS 调用 deploy.sh。"""

from __future__ import annotations

import argparse
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_CONFIG = ROOT / "src" / "main" / "resources" / "application-local.yaml"

PLACEHOLDER_HOSTS = {"replace_with_server_host"}
PLACEHOLDER_PASSWORDS = {"replace_with_ssh_password"}
PLACEHOLDER_TAGS = {"replace_with_image_tag"}

HOST_PATTERN = re.compile(r"^[a-zA-Z0-9_.-]+$")
USER_PATTERN = re.compile(r"^[a-zA-Z0-9_][a-zA-Z0-9_.-]*$")
TAG_PATTERN = re.compile(r"^[a-zA-Z0-9_][a-zA-Z0-9_.-]{0,127}$")


def _parse_scalar(raw: str) -> str:
    value = raw.strip()
    if not value:
        return ""
    if value[0] == '"':
        chars: list[str] = []
        escaped = False
        closed = False
        for ch in value[1:]:
            if escaped:
                chars.append(
                    {"n": "\n", "r": "\r", "t": "\t", '"': '"', "\\": "\\"}.get(ch, ch)
                )
                escaped = False
            elif ch == "\\":
                escaped = True
            elif ch == '"':
                closed = True
                break
            else:
                chars.append(ch)
        if not closed:
            raise ValueError(f"YAML 双引号字符串未闭合: {raw!r}")
        return "".join(chars)
    if value[0] == "'":
        chars = []
        i = 1
        closed = False
        while i < len(value):
            if value[i] == "'":
                if i + 1 < len(value) and value[i + 1] == "'":
                    chars.append("'")
                    i += 2
                    continue
                closed = True
                break
            chars.append(value[i])
            i += 1
        if not closed:
            raise ValueError(f"YAML 单引号字符串未闭合: {raw!r}")
        return "".join(chars)

    # 无引号标量：剥离空白后的行内注释
    if value.startswith("#"):
        return ""
    comment_match = re.search(r"\s+#", value)
    if comment_match:
        value = value[: comment_match.start()]
    return value.strip()


def _parse_deploy_section(text: str) -> dict[str, str] | None:
    found = False
    in_deploy = False
    deploy_indent = 0
    child_indent: int | None = None
    result: dict[str, str] = {}

    for lineno, raw_line in enumerate(text.splitlines(), start=1):
        stripped = raw_line.strip()
        if not stripped or stripped.startswith("#"):
            continue
        indent = len(raw_line) - len(raw_line.lstrip(" "))

        if not in_deploy:
            if indent == 0 and re.match(r"^deploy\s*:\s*(?:#.*)?$", stripped):
                found = True
                in_deploy = True
                deploy_indent = indent
                child_indent = None
            continue

        if indent <= deploy_indent:
            break
        if child_indent is None:
            child_indent = indent
        elif indent != child_indent:
            continue

        if ":" not in stripped:
            raise ValueError(f"第 {lineno} 行不是合法的 YAML 键值: {raw_line!r}")
        key, raw_val = stripped.split(":", 1)
        result[key.strip()] = _parse_scalar(raw_val)

    return result if found else None


def load_deploy_config(cfg_path: Path) -> dict[str, object]:
    if not cfg_path.is_file():
        raise ValueError(
            f"配置文件不存在: {cfg_path}（请复制 src/main/resources/application-local.yaml.example 为 application-local.yaml 并填写 deploy 配置）"
        )
    section = _parse_deploy_section(cfg_path.read_text(encoding="utf-8"))
    if section is None:
        raise ValueError(f"配置文件缺少 deploy 段: {cfg_path}")

    host = section.get("ssh_host", "").strip()
    user = section.get("ssh_user", "").strip()
    port_raw = section.get("ssh_port", "").strip()
    password = section.get("ssh_password", "")
    image_tag = section.get("image_tag", "").strip()

    if not host or host in PLACEHOLDER_HOSTS or not HOST_PATTERN.fullmatch(host):
        raise ValueError(f"无效的 deploy.ssh_host: {host!r}")
    if not user or not USER_PATTERN.fullmatch(user):
        raise ValueError(f"无效的 deploy.ssh_user: {user!r}")

    if "ssh_port" in section and port_raw == "":
        raise ValueError("无效的 deploy.ssh_port: ''（范围 1-65535）")
    if port_raw == "":
        port = 22
    elif not port_raw.isdecimal():
        raise ValueError(f"无效的 deploy.ssh_port: {port_raw!r}")
    else:
        port = int(port_raw)
    if not 1 <= port <= 65535:
        raise ValueError(f"无效的 deploy.ssh_port: {port}（范围 1-65535）")

    if password in PLACEHOLDER_PASSWORDS:
        raise ValueError("deploy.ssh_password 不能使用占位值")
    if not image_tag or image_tag in PLACEHOLDER_TAGS or not TAG_PATTERN.fullmatch(image_tag):
        raise ValueError(f"无效的 deploy.image_tag: {image_tag!r}")

    return {
        "host": host,
        "user": user,
        "port": port,
        "password": password,
        "image_tag": image_tag,
    }


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="从本机 YAML 读取 deploy 配置并调用 deploy/deploy.sh"
    )
    parser.add_argument(
        "--config",
        "-c",
        default="",
        help="配置文件路径（默认读取 CONFIG_FILE 或 src/main/resources/application-local.yaml）",
    )
    args = parser.parse_args(argv)

    cfg_raw = args.config.strip() or os.environ.get("CONFIG_FILE", "").strip()
    cfg_path = Path(cfg_raw).resolve() if cfg_raw else DEFAULT_CONFIG

    try:
        cfg = load_deploy_config(cfg_path)
        script = ROOT / "deploy" / "deploy.sh"
        target = f"{cfg['user']}@{cfg['host']}"
        port = str(cfg["port"])
        image_tag = str(cfg["image_tag"])
        password = str(cfg["password"])

        if password:
            with tempfile.TemporaryDirectory(prefix="rengar-springboot-deploy-") as temp_dir:
                secret = Path(temp_dir) / "password"
                secret.write_text(password, encoding="utf-8")
                secret.chmod(0o600)
                askpass = Path(temp_dir) / "askpass"
                askpass.write_text('#!/bin/sh\nexec cat "$RENGAR_PASSWORD_FILE"\n', encoding="utf-8")
                askpass.chmod(0o700)
                env = os.environ.copy()
                env.update(
                    SSH_ASKPASS=str(askpass),
                    SSH_ASKPASS_REQUIRE="force",
                    DISPLAY=env.get("DISPLAY", ":0"),
                    RENGAR_PASSWORD_FILE=str(secret),
                )
                return subprocess.run(
                    ["bash", str(script), target, port, image_tag],
                    cwd=ROOT,
                    env=env,
                    check=False,
                ).returncode
        return subprocess.run(
            ["bash", str(script), target, port, image_tag],
            cwd=ROOT,
            check=False,
        ).returncode
    except (ValueError, OSError) as exc:
        print(f"部署失败: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
