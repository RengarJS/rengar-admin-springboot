package com.rengar.module.user.controller;

import com.rengar.common.dto.BasePageResponse;
import com.rengar.common.dto.BasePrimaryKeyRequest;
import com.rengar.common.response.ApiResponse;
import com.rengar.module.user.dto.UserAddRequest;
import com.rengar.module.user.dto.UserDetailResponse;
import com.rengar.module.user.dto.UserEditRequest;
import com.rengar.module.user.dto.UserListPageRequest;
import com.rengar.module.user.dto.UserPageListItem;
import com.rengar.module.user.dto.UserPasswordRequest;
import com.rengar.module.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户管理接口
 */
@Tag(name = "用户")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "新增用户")
    @PostMapping("/add")
    public ApiResponse<Boolean> add(@Valid @RequestBody UserAddRequest request) {
        return userService.create(request);
    }

    @Operation(summary = "用户列表")
    @PostMapping("/list/page")
    public ApiResponse<BasePageResponse<UserPageListItem>> listPage(@Valid @RequestBody UserListPageRequest request) {
        return userService.listPage(request);
    }

    @Operation(summary = "用户详情")
    @PostMapping("/detail")
    public ApiResponse<UserDetailResponse> detail(@Valid @RequestBody BasePrimaryKeyRequest request) {
        return userService.detail(request.getId());
    }

    @Operation(summary = "更新用户")
    @PostMapping("/edit")
    public ApiResponse<Boolean> update(@Valid @RequestBody UserEditRequest request) {
        return userService.update(request);
    }

    @Operation(summary = "修改密码")
    @PostMapping("/password")
    public ApiResponse<Boolean> changePassword(@Valid @RequestBody UserPasswordRequest request) {
        return userService.changePassword(request);
    }

    @Operation(summary = "删除用户")
    @PostMapping("/delete")
    public ApiResponse<Boolean> remove(@Valid @RequestBody BasePrimaryKeyRequest request) {
        return userService.remove(request.getId());
    }
}
