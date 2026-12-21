package com.rengar.module.menu.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 查询子按钮列表请求
 */
@Data
public class MenuButtonListRequest {

    @NotNull(message = "父级菜单ID不能为空")
    @JsonAlias("parent_id")
    @Schema(description = "父级菜单ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer parentId;
}
