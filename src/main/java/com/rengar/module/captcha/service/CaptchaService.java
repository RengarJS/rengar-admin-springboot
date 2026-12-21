package com.rengar.module.captcha.service;

import com.rengar.common.constant.AppConstants;
import com.rengar.common.exception.BusinessException;
import com.rengar.common.response.ApiResponse;
import com.rengar.common.response.ResponseUtil;
import com.rengar.common.util.CaptchaImageUtil;
import com.rengar.module.captcha.dto.CaptchaGenerateResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.Duration;

/**
 * 图形验证码业务服务（与 rengar-admin-fastapi app/services/captcha.py 1:1 一致）
 */
@Service
@RequiredArgsConstructor
public class CaptchaService {

    private static final String CODE_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final String ID_ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int CODE_LENGTH = 4;
    private static final int ID_LENGTH = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redisTemplate;

    public ApiResponse<CaptchaGenerateResponse> generateCaptchaResponse() {
        String captchaText = randomString(CODE_ALPHABET, CODE_LENGTH);
        String captchaId = randomString(ID_ALPHABET, ID_LENGTH);
        String imageBase64 = CaptchaImageUtil.generateBase64Png(captchaText);

        redisTemplate.opsForValue().set(
                AppConstants.REDIS_CAPTCHA_PREFIX + captchaId,
                captchaText.toLowerCase(),
                Duration.ofSeconds(AppConstants.CAPTCHA_EXPIRE_SECONDS)
        );

        return ResponseUtil.success(new CaptchaGenerateResponse(captchaId, imageBase64));
    }

    public ApiResponse<Boolean> verifyCaptcha(String captchaId, String userInput) {
        String redisKey = AppConstants.REDIS_CAPTCHA_PREFIX + captchaId;
        String storedCaptcha = redisTemplate.opsForValue().get(redisKey);

        if (!StringUtils.hasText(storedCaptcha)) {
            throw BusinessException.badRequest("验证码已过期或不存在");
        }

        if (userInput == null || !storedCaptcha.equals(userInput.toLowerCase())) {
            throw BusinessException.badRequest("验证码错误");
        }

        // 验证成功后删除验证码（一次性使用）
        redisTemplate.delete(redisKey);

        return ResponseUtil.success(true);
    }

    private String randomString(String alphabet, int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(alphabet.charAt(RANDOM.nextInt(alphabet.length())));
        }
        return sb.toString();
    }
}
