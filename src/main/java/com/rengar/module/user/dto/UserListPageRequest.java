package com.rengar.module.user.dto;

import com.rengar.common.dto.BasePageRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户分页查询请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class UserListPageRequest extends BasePageRequest {

    @Schema(description = "用户名")
    private String username;
}
