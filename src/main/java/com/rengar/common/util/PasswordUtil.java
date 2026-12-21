package com.rengar.common.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.util.StringUtils;

/**
 * Bcrypt 密码哈希与校验工具（与 Python passlib/bcrypt $2b$ 完全兼容）
 */
public final class PasswordUtil {

    private static final BCryptPasswordEncoder ENCODER =
            new BCryptPasswordEncoder(BCryptPasswordEncoder.BCryptVersion.$2B);

    private PasswordUtil() {
    }

    public static String hash(String plainPassword) {
        if (!StringUtils.hasText(plainPassword)) {
            throw new IllegalArgumentException("密码不能为空");
        }
        return ENCODER.encode(plainPassword);
    }

    public static boolean verify(String plainPassword, String hashedPassword) {
        if (plainPassword == null || !StringUtils.hasText(hashedPassword)) {
            return false;
        }
        try {
            return ENCODER.matches(plainPassword, hashedPassword);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
