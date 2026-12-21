package com.rengar.module.captcha.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 验证码验证请求
 */
@Data
public class CaptchaVerifyRequest {

    @NotNull(message = "验证码ID不能为空")
    @JsonAlias("captcha_id")
    @Schema(description = "验证码ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String captchaId;

    @NotNull(message = "验证码不能为空")
    @JsonAlias("captcha_code")
    @Schema(description = "用户输入的验证码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String captchaCode;
}
