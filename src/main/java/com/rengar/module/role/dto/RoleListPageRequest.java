package com.rengar.module.role.dto;

import com.rengar.common.dto.BasePageRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色分页查询请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RoleListPageRequest extends BasePageRequest {

    @Schema(description = "角色名称")
    private String name;
}
