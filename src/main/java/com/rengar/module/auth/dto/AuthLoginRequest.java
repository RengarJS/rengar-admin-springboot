package com.rengar.module.auth.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户登录请求
 */
@Data
public class AuthLoginRequest {

    @NotNull(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名长度必须在3到20之间")
    @Schema(description = "用户名", requiredMode = Schema.RequiredMode.REQUIRED)
    private String username;

    @NotNull(message = "密码不能为空")
    @Size(min = 6, max = 24, message = "密码长度必须在6到24之间")
    @Schema(description = "密码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;

    @NotNull(message = "验证码ID不能为空")
    @JsonAlias("captcha_id")
    @Schema(description = "验证码ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String captchaId;

    @NotNull(message = "验证码不能为空")
    @JsonAlias("captcha_code")
    @Schema(description = "验证码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String captchaCode;
}
