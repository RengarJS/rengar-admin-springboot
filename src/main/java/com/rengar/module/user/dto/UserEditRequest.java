package com.rengar.module.user.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.rengar.common.constant.StatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 编辑用户请求
 */
@Data
public class UserEditRequest {

    @NotNull(message = "用户ID不能为空")
    @Schema(description = "用户ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer id;

    @Size(min = 3, max = 20, message = "用户名长度必须在3到20之间")
    @Schema(description = "用户名")
    private String username;

    @Schema(description = "用户状态")
    private StatusEnum status;

    @JsonAlias("role_ids")
    @Schema(description = "角色ID列表")
    private List<Integer> roleIds = new ArrayList<>();
}
