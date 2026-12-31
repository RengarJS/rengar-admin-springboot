package com.rengar.module.auth.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改当前用户密码请求
 */
@Data
public class AuthPasswordRequest {

    @NotBlank(message = "旧密码不能为空")
    @Size(min = 1, max = 2048, message = "旧密码密文格式错误")
    @JsonAlias("old_password")
    @Schema(description = "RSA 加密后的旧密码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String oldPassword;

    @NotBlank(message = "新密码不能为空")
    @Size(min = 1, max = 2048, message = "新密码密文格式错误")
    @JsonAlias("new_password")
    @Schema(description = "RSA 加密后的新密码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String newPassword;
}
