package com.rengar.module.user.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改指定用户密码请求
 */
@Data
public class UserPasswordRequest {

    @NotNull(message = "用户ID不能为空")
    @Schema(description = "用户ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer id;

    @NotBlank(message = "新密码不能为空")
    @Size(min = 1, max = 2048, message = "新密码密文格式错误")
    @JsonAlias("new_password")
    @Schema(description = "RSA 加密后的新密码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String newPassword;

    @NotBlank(message = "确认密码不能为空")
    @Size(min = 1, max = 2048, message = "确认密码密文格式错误")
    @JsonAlias("confirm_password")
    @Schema(description = "RSA 加密后的确认密码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String confirmPassword;
}
