package com.rengar.module.menu.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.rengar.common.constant.MenuTypeEnum;
import com.rengar.common.constant.StatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增菜单/按钮请求
 */
@Data
public class MenuAddRequest {

    @NotNull(message = "菜单名称不能为空")
    @Size(max = 50, message = "菜单名称长度不能超过50")
    @Schema(description = "菜单名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @NotNull(message = "排序不能为空")
    @Schema(description = "排序", defaultValue = "1")
    private Integer sort = 1;

    @NotNull(message = "状态不能为空")
    @Schema(description = "状态", defaultValue = "1")
    private StatusEnum status = StatusEnum.ENABLED;

    @NotNull(message = "菜单类型不能为空")
    @Schema(description = "菜单类型，1表示菜单，2表示按钮", requiredMode = Schema.RequiredMode.REQUIRED)
    private MenuTypeEnum type;

    @NotNull(message = "父级菜单ID不能为空")
    @JsonAlias("parent_id")
    @Schema(description = "父级菜单ID, 0表示根菜单", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer parentId;

    @JsonAlias("permission_id")
    @Schema(description = "权限ID")
    private Integer permissionId;
}
