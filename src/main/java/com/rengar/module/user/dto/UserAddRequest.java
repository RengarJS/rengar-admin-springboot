package com.rengar.module.user.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.rengar.common.constant.StatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 新增用户请求
 */
@Data
public class UserAddRequest {

    @NotNull(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名长度必须在3到20之间")
    @Schema(description = "用户名", requiredMode = Schema.RequiredMode.REQUIRED)
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 1, max = 2048, message = "密码密文格式错误")
    @Schema(description = "RSA 加密后的密码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;

    @NotNull(message = "用户状态不能为空")
    @Schema(description = "用户状态", defaultValue = "1")
    private StatusEnum status = StatusEnum.ENABLED;

    @JsonAlias("role_ids")
    @Schema(description = "角色ID列表")
    private List<Integer> roleIds = new ArrayList<>();
}
