package com.rengar.module.captcha.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 滑块拼图验证码生成响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CaptchaGenerateResponse {

    @Schema(description = "验证码ID")
    private String captchaId;

    @Schema(description = "带缺口的背景图(base64 PNG)")
    private String backgroundImage;

    @Schema(description = "拼图块(base64 RGBA PNG)")
    private String puzzleImage;

    @Schema(description = "背景图宽度")
    private Integer width;

    @Schema(description = "背景图高度")
    private Integer height;

    @Schema(description = "拼图块尺寸")
    private Integer puzzleSize;

    @Schema(description = "拼图块纵坐标")
    private Integer y;
}
