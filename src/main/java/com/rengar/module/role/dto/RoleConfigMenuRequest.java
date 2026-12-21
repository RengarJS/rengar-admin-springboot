package com.rengar.module.role.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 角色配置菜单请求
 */
@Data
public class RoleConfigMenuRequest {

    @NotNull(message = "角色ID不能为空")
    @Schema(description = "角色ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer id;

    @NotNull(message = "菜单列表不能为空")
    @JsonAlias("menu_ids")
    @Schema(description = "菜单列表", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Integer> menuIds;
}
