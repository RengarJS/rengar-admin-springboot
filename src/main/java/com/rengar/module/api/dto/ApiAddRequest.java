package com.rengar.module.api.dto;

import com.rengar.common.constant.StatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增接口请求
 */
@Data
public class ApiAddRequest {

    @NotBlank(message = "接口名称不能为空")
    @Size(max = 50, message = "接口名称长度不能超过50")
    @Schema(description = "接口名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Size(min = 1, max = 50, message = "模块分组长度必须在1到50之间")
    @Schema(description = "模块分组", defaultValue = "默认分组")
    private String group = "默认分组";

    @Size(min = 3, max = 16, message = "请求方法长度必须在3到16之间")
    @Schema(description = "请求方法", defaultValue = "POST")
    private String method = "POST";

    @NotBlank(message = "接口路径不能为空")
    @Size(min = 1, max = 200, message = "接口路径长度必须在1到200之间")
    @Schema(description = "接口路径", requiredMode = Schema.RequiredMode.REQUIRED)
    private String path;

    @Schema(description = "接口状态", defaultValue = "1")
    private StatusEnum status = StatusEnum.ENABLED;
}
