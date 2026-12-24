package com.rengar.module.captcha.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 滑块拼图验证码验证请求
 */
@Data
public class CaptchaVerifyRequest {

    @NotBlank(message = "验证码ID不能为空")
    @JsonAlias("captcha_id")
    @Schema(description = "验证码ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String captchaId;

    @NotNull(message = "滑块位置不能为空")
    @Schema(description = "用户拖动后的X坐标", requiredMode = Schema.RequiredMode.REQUIRED)
    private Double x;

    @Min(value = 0, message = "拖动耗时不能为负数")
    @Schema(description = "拖动耗时(ms)")
    private Double duration;

    @Valid
    @Size(max = 500, message = "轨迹点过多")
    @Schema(description = "拖动轨迹点")
    private List<TrailPoint> trail;

    @Data
    public static class TrailPoint {
        @NotNull
        private Double x;

        @NotNull
        private Double y;

        @NotNull
        @Min(0)
        private Double t;
    }
}
