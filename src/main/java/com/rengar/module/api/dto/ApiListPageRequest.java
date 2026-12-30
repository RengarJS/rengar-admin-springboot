package com.rengar.module.api.dto;

import com.rengar.common.constant.StatusEnum;
import com.rengar.common.dto.BasePageRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 接口分页查询请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ApiListPageRequest extends BasePageRequest {

    @Schema(description = "接口名称")
    private String name;

    @Schema(description = "模块分组")
    private String group;

    @Schema(description = "请求方法")
    private String method;

    @Schema(description = "接口路径")
    private String path;

    @Schema(description = "接口状态")
    private StatusEnum status;
}
