package com.rengar.security;

/**
 * JWT 载荷数据结构
 */
public record TokenPayload(Integer id, String username) {
}
