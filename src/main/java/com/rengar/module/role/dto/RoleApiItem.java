package com.rengar.module.role.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 角色绑定的单个接口标识（method + path）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoleApiItem {

    @NotBlank(message = "请求方法不能为空")
    @Size(min = 3, max = 16, message = "请求方法长度必须在3到16之间")
    @Schema(description = "请求方法", example = "POST", requiredMode = Schema.RequiredMode.REQUIRED)
    private String method;

    @NotBlank(message = "接口路径不能为空")
    @Size(min = 1, max = 200, message = "接口路径长度必须在1到200之间")
    @Schema(description = "接口路径", example = "/user/list/page", requiredMode = Schema.RequiredMode.REQUIRED)
    private String path;
}
