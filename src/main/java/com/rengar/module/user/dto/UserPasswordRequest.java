package com.rengar.module.user.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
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

    @NotNull(message = "新密码不能为空")
    @Size(min = 6, max = 128, message = "新密码长度必须在6到128之间")
    @JsonAlias("new_password")
    @Schema(description = "新密码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String newPassword;

    @NotNull(message = "确认密码不能为空")
    @Size(min = 6, max = 128, message = "确认密码长度必须在6到128之间")
    @JsonAlias("confirm_password")
    @Schema(description = "确认密码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String confirmPassword;

    @JsonIgnore
    @AssertTrue(message = "两次输入的密码不一致")
    public boolean isPasswordsMatch() {
        if (newPassword == null || confirmPassword == null) {
            return true;
        }
        return newPassword.equals(confirmPassword);
    }
}
