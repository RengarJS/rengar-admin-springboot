package com.rengar.module.captcha.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 滑块拼图验证码校验响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CaptchaVerifyResponse {

    @Schema(description = "一次性登录验证凭证")
    private String captchaToken;
}
