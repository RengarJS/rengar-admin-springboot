package com.rengar.module.captcha.service;

import com.rengar.common.constant.AppConstants;
import com.rengar.common.exception.BusinessException;
import com.rengar.common.response.ApiResponse;
import com.rengar.common.response.ResponseUtil;
import com.rengar.common.util.CaptchaImageUtil;
import com.rengar.module.captcha.dto.CaptchaGenerateResponse;
import com.rengar.module.captcha.dto.CaptchaVerifyRequest;
import com.rengar.module.captcha.dto.CaptchaVerifyResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Map;

/**
 * 滑块拼图验证码业务服务（与 NestJS / FastAPI 1:1 协议一致）
 */
@Service
@RequiredArgsConstructor
public class CaptchaService {

    private static final String ID_ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int ID_LENGTH = 32;
    private static final double CAPTCHA_TOLERANCE_PX = 5.0;
    private static final double MIN_DRAG_DURATION_MS = 150.0;
    private static final double MAX_DRAG_DURATION_MS = 15000.0;
    private static final int MIN_TRAIL_POINTS = 3;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public ApiResponse<CaptchaGenerateResponse> generateCaptchaResponse() {
        String captchaId = randomString(ID_ALPHABET, ID_LENGTH);
        CaptchaImageUtil.SliderPuzzleResult slider = CaptchaImageUtil.generateSliderPuzzle();

        String payload = objectMapper.writeValueAsString(Map.of("x", slider.x(), "y", slider.y()));
        redisTemplate.opsForValue().set(
                AppConstants.REDIS_CAPTCHA_PREFIX + captchaId,
                payload,
                Duration.ofSeconds(AppConstants.CAPTCHA_EXPIRE_SECONDS)
        );

        return ResponseUtil.success(new CaptchaGenerateResponse(
                captchaId,
                slider.backgroundImage(),
                slider.puzzleImage(),
                slider.width(),
                slider.height(),
                slider.puzzleSize(),
                slider.y()
        ));
    }

    public ApiResponse<CaptchaVerifyResponse> verifyCaptcha(CaptchaVerifyRequest request) {
        String redisKey = AppConstants.REDIS_CAPTCHA_PREFIX + request.getCaptchaId();
        String raw = redisTemplate.opsForValue().get(redisKey);

        if (!StringUtils.hasText(raw)) {
            throw BusinessException.badRequest("验证码已过期或不存在");
        }

        // 无论成功或失败均立即删除，防止 X 坐标枚举爆破
        redisTemplate.delete(redisKey);

        double targetX;
        try {
            JsonNode node = objectMapper.readTree(raw);
            if (!node.has("x")) {
                throw BusinessException.badRequest("验证码已过期或不存在");
            }
            targetX = node.get("x").asDouble();
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw BusinessException.badRequest("验证码已过期或不存在");
        }

        if (request.getX() == null || Math.abs(request.getX() - targetX) > CAPTCHA_TOLERANCE_PX) {
            throw BusinessException.badRequest("滑块验证失败，请重试");
        }

        if (request.getDuration() != null
                && (request.getDuration() < MIN_DRAG_DURATION_MS || request.getDuration() > MAX_DRAG_DURATION_MS)) {
            throw BusinessException.badRequest("滑块验证失败，请重试");
        }

        if (request.getTrail() != null && request.getTrail().size() < MIN_TRAIL_POINTS) {
            throw BusinessException.badRequest("滑块验证失败，请重试");
        }

        String captchaToken = randomString(ID_ALPHABET, ID_LENGTH);
        redisTemplate.opsForValue().set(
                AppConstants.REDIS_CAPTCHA_TOKEN_PREFIX + captchaToken,
                "1",
                Duration.ofSeconds(AppConstants.CAPTCHA_TOKEN_EXPIRE_SECONDS)
        );

        return ResponseUtil.success(new CaptchaVerifyResponse(captchaToken));
    }

    public void consumeCaptchaToken(String captchaToken) {
        if (!StringUtils.hasText(captchaToken)) {
            throw BusinessException.badRequest("验证码已失效，请重新验证");
        }
        String tokenKey = AppConstants.REDIS_CAPTCHA_TOKEN_PREFIX + captchaToken;
        String stored = redisTemplate.opsForValue().get(tokenKey);
        if (!StringUtils.hasText(stored)) {
            throw BusinessException.badRequest("验证码已失效，请重新验证");
        }
        redisTemplate.delete(tokenKey);
    }

    private String randomString(String alphabet, int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(alphabet.charAt(RANDOM.nextInt(alphabet.length())));
        }
        return sb.toString();
    }
}
