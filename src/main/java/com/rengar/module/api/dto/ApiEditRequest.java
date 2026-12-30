package com.rengar.module.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 更新接口请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ApiEditRequest extends ApiAddRequest {

    @NotNull(message = "接口ID不能为空")
    @Schema(description = "接口ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer id;
}
