package com.rengar.module.auth.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改当前用户密码请求
 */
@Data
public class AuthPasswordRequest {

    @NotNull(message = "旧密码不能为空")
    @Size(min = 6, max = 24, message = "旧密码长度必须在6到24之间")
    @JsonAlias("old_password")
    @Schema(description = "旧密码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String oldPassword;

    @NotNull(message = "新密码不能为空")
    @Size(min = 6, max = 24, message = "新密码长度必须在6到24之间")
    @JsonAlias("new_password")
    @Schema(description = "新密码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String newPassword;
}
