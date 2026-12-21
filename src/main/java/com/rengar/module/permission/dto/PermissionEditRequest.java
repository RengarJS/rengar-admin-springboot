package com.rengar.module.permission.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 编辑权限请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PermissionEditRequest extends PermissionAddRequest {

    @NotNull(message = "权限ID不能为空")
    @Schema(description = "权限ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer id;
}
