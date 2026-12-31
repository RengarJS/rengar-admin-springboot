package com.rengar.module.auth.service;

import com.rengar.common.constant.AppConstants;
import com.rengar.common.exception.BusinessException;
import com.rengar.common.util.RsaCryptoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.security.PrivateKey;
import java.util.Map;

/**
 * 密码传输 RSA 密钥管理与解密服务（密钥对持久化于 Redis，支持多实例与跨后端共享）
 */
@Service
@RequiredArgsConstructor
public class PasswordCryptoService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private volatile String cachedPrivatePem;
    private volatile PrivateKey cachedPrivateKey;

    public RsaCryptoUtil.PemKeyPair getKeyPair() {
        String raw = redisTemplate.opsForValue().get(AppConstants.REDIS_AUTH_RSA_KEYPAIR_KEY);
        if (StringUtils.hasText(raw)) {
            return parseKeyPairJson(raw);
        }

        RsaCryptoUtil.PemKeyPair generated = RsaCryptoUtil.generateKeyPairPem();
        String payload = objectMapper.writeValueAsString(Map.of(
                "publicKey", generated.publicKey(),
                "privateKey", generated.privateKey()
        ));

        Boolean created = redisTemplate.opsForValue().setIfAbsent(AppConstants.REDIS_AUTH_RSA_KEYPAIR_KEY, payload);
        if (Boolean.TRUE.equals(created)) {
            return generated;
        }

        String existing = redisTemplate.opsForValue().get(AppConstants.REDIS_AUTH_RSA_KEYPAIR_KEY);
        if (StringUtils.hasText(existing)) {
            return parseKeyPairJson(existing);
        }
        return generated;
    }

    public String getPublicKey() {
        return getKeyPair().publicKey();
    }

    public String decryptPassword(String ciphertext, int minLength, int maxLength, String fieldName) {
        if (!StringUtils.hasText(ciphertext)) {
            throw BusinessException.badRequest("密码解密失败，请刷新页面后重试");
        }

        String plainPassword;
        try {
            String privatePem = getKeyPair().privateKey();
            PrivateKey privateKey = getOrParsePrivateKey(privatePem);
            plainPassword = RsaCryptoUtil.decrypt(ciphertext, privateKey);
        } catch (Exception ex) {
            throw BusinessException.badRequest("密码解密失败，请刷新页面后重试");
        }

        if (plainPassword.length() < minLength || plainPassword.length() > maxLength) {
            throw BusinessException.badRequest(fieldName + "长度必须在" + minLength + "到" + maxLength + "之间");
        }

        return plainPassword;
    }

    private PrivateKey getOrParsePrivateKey(String privatePem) {
        if (privatePem.equals(cachedPrivatePem) && cachedPrivateKey != null) {
            return cachedPrivateKey;
        }
        synchronized (this) {
            if (privatePem.equals(cachedPrivatePem) && cachedPrivateKey != null) {
                return cachedPrivateKey;
            }
            PrivateKey parsed = RsaCryptoUtil.parsePrivateKey(privatePem);
            cachedPrivatePem = privatePem;
            cachedPrivateKey = parsed;
            return parsed;
        }
    }

    private RsaCryptoUtil.PemKeyPair parseKeyPairJson(String raw) {
        try {
            JsonNode node = objectMapper.readTree(raw);
            String publicKey = node.path("publicKey").asString();
            String privateKey = node.path("privateKey").asString();
            if (!StringUtils.hasText(publicKey) || !StringUtils.hasText(privateKey)) {
                throw new IllegalStateException("Invalid RSA keypair format in Redis");
            }
            return new RsaCryptoUtil.PemKeyPair(publicKey, privateKey);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse RSA keypair from Redis", ex);
        }
    }
}
