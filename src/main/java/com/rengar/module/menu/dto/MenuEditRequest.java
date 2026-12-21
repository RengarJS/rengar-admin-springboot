package com.rengar.module.menu.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 编辑菜单/按钮请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MenuEditRequest extends MenuAddRequest {

    @NotNull(message = "菜单ID不能为空")
    @Schema(description = "菜单ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer id;
}
