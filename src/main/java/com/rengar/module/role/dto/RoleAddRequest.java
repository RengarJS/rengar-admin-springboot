package com.rengar.module.role.dto;

import com.rengar.common.constant.StatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增角色请求
 */
@Data
public class RoleAddRequest {

    @NotNull(message = "角色名称不能为空")
    @Size(min = 2, max = 20, message = "角色名称长度必须在2到20之间")
    @Schema(description = "角色名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @NotNull(message = "角色状态不能为空")
    @Schema(description = "角色状态", defaultValue = "1")
    private StatusEnum status = StatusEnum.ENABLED;

    @NotNull(message = "排序不能为空")
    @Schema(description = "排序", defaultValue = "1")
    private Integer sort = 1;
}
