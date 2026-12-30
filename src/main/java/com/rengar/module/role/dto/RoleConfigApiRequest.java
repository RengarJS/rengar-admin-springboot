package com.rengar.module.role.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 角色配置接口请求
 */
@Data
public class RoleConfigApiRequest {

    @NotNull(message = "角色ID不能为空")
    @Schema(description = "角色ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer id;

    @Valid
    @NotNull(message = "接口列表不能为空")
    @Schema(description = "接口列表（method + path）", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<RoleApiItem> apis;
}
