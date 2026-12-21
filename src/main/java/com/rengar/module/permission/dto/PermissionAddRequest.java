package com.rengar.module.permission.dto;

import com.rengar.common.constant.StatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增权限请求
 */
@Data
public class PermissionAddRequest {

    @NotNull(message = "权限名称不能为空")
    @Size(max = 50, message = "权限名称长度不能超过50")
    @Schema(description = "权限名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @NotNull(message = "权限路径不能为空")
    @Size(min = 3, max = 200, message = "权限路径长度必须在3到200之间")
    @Schema(description = "权限路径", requiredMode = Schema.RequiredMode.REQUIRED)
    private String path;

    @NotNull(message = "权限状态不能为空")
    @Schema(description = "权限状态", defaultValue = "1")
    private StatusEnum status = StatusEnum.ENABLED;
}
