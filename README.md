# Rengar Admin Spring Boot 后台管理系统

基于 **Spring Boot 4 + MySQL 8 + Redis + MyBatis-Plus** 构建的现代化后台管理服务，1:1 还原 `rengar-admin-fastapi`，所有接口路径、请求/响应参数、状态码、JWT/Redis 缓存策略、MySQL 表结构与权限控制完全一致。

## 技术栈

- **Java**: 21
- **框架**: Spring Boot 4.2.1 (Web MVC / Validation / Data Redis)
- **持久层**: MyBatis-Plus 3.5.19 + MySQL 8
- **缓存**: Redis (StringRedisTemplate / Lettuce)
- **鉴权**: Sa-Token 1.46.0（Spring Boot 4 Starter + Redis Template + JWT Simple 模式）+ Spring Security Crypto (BCrypt `$2b$`)
- **文档**: Springdoc OpenAPI 3 (Swagger UI `/docs`)

## 目录结构

```text
src/main/java/com/rengar/
├── RengarAdminSpringbootApplication.java
├── common/
│   ├── constant/        # 常量、StatusEnum、MenuTypeEnum
│   ├── dto/             # BasePageRequest、BasePageResponse、BasePrimaryKeyRequest
│   ├── entity/          # BaseEntity（自增主键 + UTC 时间自动填充）
│   ├── exception/       # BusinessException、GlobalExceptionHandler
│   ├── response/        # ApiResponse、ResponseUtil
│   └── util/            # CaptchaImageUtil、PageUtil、PasswordUtil
├── config/              # CORS、JWT、MyBatis-Plus、OpenAPI、Redis 检查、Sa-Token 配置
├── init/                # sync_data、sync_api 与 sync_user 初始化任务
├── security/            # Sa-Token StpInterfaceImpl、@CurrentUser 与参数解析器
└── module/
    ├── auth/            # 登录、详情、登出、修改密码
    ├── captcha/         # 图形验证码生成与校验
    ├── menu/            # 菜单树、按钮列表、菜单增删改查
    ├── api/             # 接口分页、启用列表、增删改查
    ├── role/            # 角色分页、启用列表、菜单配置、接口配置、增删改查
    └── user/            # 用户分页、详情、密码重置、增删改查
```

## 快速启动

### 1. 环境配置

本项目采用 Spring Boot 标准多环境 YAML 配置（`application.yaml` + `application-{dev,test,prod}.yaml`），支持通过环境变量或启动参数覆盖配置项。

本地开发（默认 `dev` 环境）推荐复制本地覆盖模板并填写本机 MySQL、Redis 及 JWT 密钥（`application-local.yaml` 已被 Git 忽略，且打包 JAR 时会自动排除）：

```bash
cp src/main/resources/application-local.yaml.example src/main/resources/application-local.yaml
```

生产或测试环境（`prod` / `test`）不会加载 `application-local.yaml`，请通过系统环境变量（如 `DB_HOST`、`DB_USERNAME`、`DB_PASSWORD`、`REDIS_HOST`、`REDIS_PASSWORD`、`TOKEN_SECRET_KEY` 或 Spring 标准环境变量）、JVM 参数或外部配置文件（`--spring.config.additional-location=...`）注入真实配置。

### 2. 初始化数据库与基础数据

推荐在空库中运行 `sync_data` 任务，自动执行 [rengar_admin.sql](src/main/resources/db/rengar_admin.sql) 完成建表及菜单、权限、角色、默认管理员等初始数据同步（注意：该 SQL 会重建同名表，请在空库或确认可覆盖数据时执行）：

```bash
# 执行 db/rengar_admin.sql 同步数据库表结构与初始数据
./mvnw spring-boot:run -Dspring-boot.run.arguments="--init.task=sync_data"

# 增量同步受控接口到 apis 表（按 method + path 幂等更新，保留既有 ID 与启停状态）
./mvnw spring-boot:run -Dspring-boot.run.arguments="--init.task=sync_api"
```

如果已有表结构、仅需单独初始化默认管理员账号，可运行 `sync_user`：

```bash
# 创建默认管理员角色与账号（admin / admin@2027）
./mvnw spring-boot:run -Dspring-boot.run.arguments="--init.task=sync_user"
```

### 3. 启动服务

```bash
# 默认加载 dev 环境（自动叠加本地 application-local.yaml），监听 127.0.0.1:8000
./mvnw spring-boot:run

# 指定 prod 环境（不加载 application-local.yaml，通过环境变量或外部配置注入凭据）
SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run
```

启动后访问 Swagger 文档：`http://127.0.0.1:8000/docs`

## 生产部署

在项目根目录支持以下两种部署方式（需要 SSH、Docker Buildx、JDK 21、Maven Wrapper 和 Python 3。构建跳过会写入数据库的集成测试）：

1. **读取本机 `deploy` 配置（推荐）**：在被 `.gitignore` 忽略且打包 JAR 时自动排除的 `src/main/resources/application-local.yaml`（或通过 `CONFIG_FILE` / `--config` 指定的文件）中填写模板里的 `deploy` 段（`ssh_host`、`ssh_user`、`ssh_port`、`ssh_password`、`image_tag`；若使用 SSH 密钥登录可留空 `ssh_password`），然后执行：
   ```bash
   ./deploy/deploy.sh
   # 或指定配置文件：python3 deploy/publish.py --config /path/to/deploy.yaml
   ```
   部署脚本会通过临时 `SSH_ASKPASS` 文件安全传递 `ssh_password`（执行完毕自动清理），不会将密码暴露在命令行参数中。

2. **直接传参**：`./deploy/deploy.sh root@服务器地址 22 1.0.0`，最后一个参数为镜像标签。

服务器需要 Docker、Bash、flock、curl 和 Python 3。预先配置 `/opt/rengar-admin-springboot/env/.env.prod`（权限 600），填写 DB_HOST、DB_PORT、DB_DATABASE、DB_USERNAME、DB_PASSWORD、REDIS_HOST、REDIS_PORT、REDIS_DB、REDIS_PASSWORD、TOKEN_SECRET_KEY、TOKEN_ALGORITHM、TOKEN_EXPIRE_MINUTES。使用 shared-services 网络中的 mysql8 和 redis。脚本不上传本地凭据，不运行初始化或迁移。

部署会替换当前对外服务的后端。脚本先在临时回环端口检查验证码接口，再接管 `127.0.0.1:8000`，切换可能短暂中断。正式端口或 `https://rengar-admin-api.rengarjs.cn` 检查失败时恢复原服务。跨框架切换保留已停止的旧容器。
