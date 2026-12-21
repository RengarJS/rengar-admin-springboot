package com.rengar.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 通用分页请求参数
 */
@Data
public class BasePageRequest {

    @NotNull(message = "页码不能为空")
    @Min(value = 1, message = "页码必须大于等于1")
    @Schema(description = "页码", minimum = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer current;

    @NotNull(message = "每页数量不能为空")
    @Min(value = 1, message = "每页数量必须大于等于1")
    @Schema(description = "每页数量", minimum = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer size;
}
