package com.rengar.module.permission.dto;

import com.rengar.common.constant.StatusEnum;
import com.rengar.common.dto.BasePageRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 权限分页查询请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PermissionListPageRequest extends BasePageRequest {

    @Schema(description = "权限名称")
    private String name;

    @Schema(description = "权限路径")
    private String path;

    @Schema(description = "权限状态")
    private StatusEnum status;
}
