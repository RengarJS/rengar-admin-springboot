package com.rengar.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.rengar.common.constant.AppConstants;
import com.rengar.config.JwtProperties;
import com.rengar.module.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;

/**
 * JWT 令牌签发、校验与 Redis 缓存管理（与 rengar-admin-fastapi app/utils/jwt.py 1:1 一致）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenService {

    private final JwtProperties jwtProperties;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public String createToken(User user) {
        Instant now = Instant.now();
        Instant expireAt = now.plus(jwtProperties.getExpireMinutes(), ChronoUnit.MINUTES);

        String token = JWT.create()
                .withSubject(user.getUsername())
                .withClaim("id", user.getId())
                .withExpiresAt(expireAt)
                .sign(resolveAlgorithm());

        long expireSeconds = Math.max(1L, Duration.between(Instant.now(), expireAt).getSeconds());
        String validKey = AppConstants.REDIS_VALID_TOKEN_PREFIX + user.getId() + ":" + token;
        redisTemplate.opsForValue().set(validKey, "1", Duration.ofSeconds(expireSeconds));
        // 若同一秒内重新签发了相同令牌，清理可能残留的无效验证缓存
        redisTemplate.delete(AppConstants.REDIS_TOKEN_VERIFICATION_PREFIX + token);

        return token;
    }

    public TokenPayload verifyToken(String token) {
        if (!StringUtils.hasText(token)) {
            return null;
        }

        String verificationKey = AppConstants.REDIS_TOKEN_VERIFICATION_PREFIX + token;
        String cached = safeGet(verificationKey);
        if (cached != null) {
            if ("null".equals(cached.trim())) {
                return null;
            }
            try {
                TokenPayload cachedPayload = objectMapper.readValue(cached, TokenPayload.class);
                if (cachedPayload != null && cachedPayload.id() != null && cachedPayload.username() != null) {
                    return cachedPayload;
                }
            } catch (Exception ex) {
                log.debug("Failed to parse cached token verification: {}", ex.getMessage());
            }
        }

        try {
            JWTVerifier verifier = JWT.require(resolveAlgorithm()).build();
            DecodedJWT decoded = verifier.verify(token);

            Integer id = decoded.getClaim("id").asInt();
            String username = decoded.getSubject();

            if (id == null || !StringUtils.hasText(username)) {
                cacheVerificationNull(verificationKey);
                return null;
            }

            String validKey = AppConstants.REDIS_VALID_TOKEN_PREFIX + id + ":" + token;
            if (!safeExists(validKey)) {
                cacheVerificationNull(verificationKey);
                return null;
            }

            TokenPayload payload = new TokenPayload(id, username);
            try {
                String json = objectMapper.writeValueAsString(payload);
                safeSet(verificationKey, json, AppConstants.TOKEN_VERIFICATION_EXPIRE_SECONDS);
            } catch (Exception ex) {
                log.debug("Failed to cache token verification: {}", ex.getMessage());
            }
            return payload;
        } catch (JWTVerificationException ex) {
            cacheVerificationNull(verificationKey);
            return null;
        }
    }

    public boolean invalidateTokens(Integer userId) {
        if (userId == null) {
            return false;
        }
        try {
            String pattern = AppConstants.REDIS_VALID_TOKEN_PREFIX + userId + ":*";
            Set<String> tokenKeys = redisTemplate.keys(pattern);
            if (tokenKeys != null && !tokenKeys.isEmpty()) {
                redisTemplate.delete(tokenKeys);
                for (String key : tokenKeys) {
                    String[] parts = key.split(":", 3);
                    if (parts.length == 3) {
                        String token = parts[2];
                        redisTemplate.delete(AppConstants.REDIS_TOKEN_VERIFICATION_PREFIX + token);
                        redisTemplate.delete(AppConstants.REDIS_USER_INFO_PREFIX + token);
                    }
                }
            }
            return true;
        } catch (Exception ex) {
            log.error("Failed to invalidate tokens for userId={}: {}", userId, ex.getMessage());
            return false;
        }
    }

    private Algorithm resolveAlgorithm() {
        String alg = jwtProperties.getAlgorithm();
        String secret = jwtProperties.getSecretKey();
        if ("HS384".equalsIgnoreCase(alg)) {
            return Algorithm.HMAC384(secret);
        }
        if ("HS512".equalsIgnoreCase(alg)) {
            return Algorithm.HMAC512(secret);
        }
        return Algorithm.HMAC256(secret);
    }

    private void cacheVerificationNull(String key) {
        safeSet(key, "null", AppConstants.TOKEN_VERIFICATION_EXPIRE_SECONDS);
    }

    private String safeGet(String key) {
        try {
            return redisTemplate.opsForValue().get(key);
        } catch (Exception ex) {
            log.error("Redis GET操作失败: key={}, error={}", key, ex.getMessage());
            return null;
        }
    }

    private void safeSet(String key, String value, long expireSeconds) {
        try {
            redisTemplate.opsForValue().set(key, value, Duration.ofSeconds(expireSeconds));
        } catch (Exception ex) {
            log.error("Redis SET操作失败: key={}, error={}", key, ex.getMessage());
        }
    }

    private boolean safeExists(String key) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (Exception ex) {
            log.error("Redis EXISTS操作失败: key={}, error={}", key, ex.getMessage());
            return false;
        }
    }
}
