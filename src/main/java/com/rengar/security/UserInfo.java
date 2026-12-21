package com.rengar.security;

/**
 * 当前登录用户信息
 */
public record UserInfo(Integer id, String username, String token) {
}
