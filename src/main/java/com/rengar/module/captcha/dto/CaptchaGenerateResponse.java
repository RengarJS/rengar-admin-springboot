package com.rengar.module.captcha.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 验证码生成响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CaptchaGenerateResponse {

    @Schema(description = "验证码ID")
    private String captchaId;

    @Schema(description = "验证码图片(base64编码)")
    private String image;
}
