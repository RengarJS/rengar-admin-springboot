package com.rengar.module.role.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 编辑角色请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RoleEditRequest extends RoleAddRequest {

    @NotNull(message = "角色ID不能为空")
    @Schema(description = "角色ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer id;
}
