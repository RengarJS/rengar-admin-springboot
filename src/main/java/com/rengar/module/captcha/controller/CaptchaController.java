package com.rengar.module.captcha.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import com.rengar.common.response.ApiResponse;
import com.rengar.module.captcha.dto.CaptchaGenerateResponse;
import com.rengar.module.captcha.dto.CaptchaVerifyRequest;
import com.rengar.module.captcha.dto.CaptchaVerifyResponse;
import com.rengar.module.captcha.service.CaptchaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 滑块拼图验证码接口
 */
@SaIgnore
@Tag(name = "验证码")
@RestController
@RequestMapping("/captcha")
@RequiredArgsConstructor
public class CaptchaController {

    private final CaptchaService captchaService;

    @Operation(summary = "生成滑块拼图验证码")
    @PostMapping("/generate")
    public ApiResponse<CaptchaGenerateResponse> generateCaptcha() {
        return captchaService.generateCaptchaResponse();
    }

    @Operation(summary = "校验滑块拼图验证码")
    @PostMapping("/verify")
    public ApiResponse<CaptchaVerifyResponse> verifyCaptcha(@Valid @RequestBody CaptchaVerifyRequest request) {
        return captchaService.verifyCaptcha(request);
    }
}
