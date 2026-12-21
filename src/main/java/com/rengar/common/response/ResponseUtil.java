package com.rengar.common.response;

/**
 * 统一响应构造方法
 */
public final class ResponseUtil {

    public static final String SUCCESS_CODE = "000000";
    public static final String SUCCESS_MESSAGE = "success";
    public static final String FAIL_CODE = "-1";
    public static final String UNAUTH_CODE = "401";
    public static final String UNAUTH_MESSAGE = "unauthorized";

    private ResponseUtil() {
    }

    public static <T> ApiResponse<T> success() {
        return new ApiResponse<>(SUCCESS_CODE, SUCCESS_MESSAGE, null);
    }

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(SUCCESS_CODE, SUCCESS_MESSAGE, data);
    }

    public static <T> ApiResponse<T> fail() {
        return fail("fail");
    }

    public static <T> ApiResponse<T> fail(String message) {
        return new ApiResponse<>(FAIL_CODE, message, null);
    }

    public static <T> ApiResponse<T> unauth() {
        return unauth(UNAUTH_MESSAGE);
    }

    public static <T> ApiResponse<T> unauth(String message) {
        return new ApiResponse<>(UNAUTH_CODE, message, null);
    }
}
