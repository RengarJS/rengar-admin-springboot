package com.rengar.common.constant;

/**
 * 全局常量定义
 */
public final class AppConstants {

    private AppConstants() {
    }

    public static final int ADMIN_ROLE_ID = 1;

    // Redis key 前缀（与 rengar-admin-fastapi 保持 1:1 一致）
    public static final String REDIS_CAPTCHA_PREFIX = "captcha:";
    public static final String REDIS_VALID_TOKEN_PREFIX = "valid_token:";
    public static final String REDIS_TOKEN_VERIFICATION_PREFIX = "token_verification:";
    public static final String REDIS_USER_INFO_PREFIX = "user_info:";
    public static final String REDIS_USER_PERMISSION_PREFIX = "user_permission:";
    public static final String REDIS_USER_DETAIL_PREFIX = "user_detail:";

    // Redis 缓存过期时间（秒）
    public static final long CAPTCHA_EXPIRE_SECONDS = 300L;
    public static final long TOKEN_VERIFICATION_EXPIRE_SECONDS = 300L;
    public static final long USER_INFO_EXPIRE_SECONDS = 600L;
    public static final long USER_PERMISSION_EXPIRE_SECONDS = 300L;

    // Request 属性键
    public static final String CURRENT_USER_ATTRIBUTE = "CURRENT_USER_INFO";
}
