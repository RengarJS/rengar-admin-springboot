package com.rengar.module.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 当前登录用户详情响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthDetailResponse {

    @Schema(description = "用户ID")
    private Integer id;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "用户角色代码")
    private List<String> codes;
}
