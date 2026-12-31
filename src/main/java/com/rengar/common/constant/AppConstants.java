package com.rengar.common.constant;

/**
 * 全局常量定义
 */
public final class AppConstants {

    private AppConstants() {
    }

    public static final int ADMIN_ROLE_ID = 1;
    public static final String ADMIN_ROLE_CODE = "admin";
    public static final String EXTRA_USERNAME = "username";

    // Redis key 前缀
    public static final String REDIS_CAPTCHA_PREFIX = "captcha:";
    public static final String REDIS_CAPTCHA_TOKEN_PREFIX = "captcha:token:";
    public static final String REDIS_AUTH_RSA_KEYPAIR_KEY = "auth:rsa:keypair";

    // Redis 缓存过期时间（秒）
    public static final long CAPTCHA_EXPIRE_SECONDS = 120L;
    public static final long CAPTCHA_TOKEN_EXPIRE_SECONDS = 120L;
}
