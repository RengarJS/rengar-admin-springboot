package com.rengar.module.permission.controller;

import com.rengar.common.dto.BasePageResponse;
import com.rengar.common.dto.BasePrimaryKeyRequest;
import com.rengar.common.response.ApiResponse;
import com.rengar.module.permission.dto.PermissionAddRequest;
import com.rengar.module.permission.dto.PermissionDetailResponse;
import com.rengar.module.permission.dto.PermissionEditRequest;
import com.rengar.module.permission.dto.PermissionListPageRequest;
import com.rengar.module.permission.service.PermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 权限管理接口
 */
@Tag(name = "权限")
@RestController
@RequestMapping("/permission")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionService permissionService;

    @Operation(summary = "新增权限")
    @PostMapping("/add")
    public ApiResponse<Boolean> add(@Valid @RequestBody PermissionAddRequest request) {
        return permissionService.create(request);
    }

    @Operation(summary = "权限列表")
    @PostMapping("/list/page")
    public ApiResponse<BasePageResponse<PermissionDetailResponse>> listPage(
            @Valid @RequestBody PermissionListPageRequest request
    ) {
        return permissionService.listPage(request);
    }

    @Operation(summary = "权限详情")
    @PostMapping("/detail")
    public ApiResponse<PermissionDetailResponse> detail(@Valid @RequestBody BasePrimaryKeyRequest request) {
        return permissionService.detail(request.getId());
    }

    @Operation(summary = "更新权限")
    @PostMapping("/edit")
    public ApiResponse<Boolean> update(@Valid @RequestBody PermissionEditRequest request) {
        return permissionService.update(request);
    }

    @Operation(summary = "删除权限")
    @PostMapping("/delete")
    public ApiResponse<Boolean> remove(@Valid @RequestBody BasePrimaryKeyRequest request) {
        return permissionService.remove(request.getId());
    }

    @Operation(summary = "获取启用的权限")
    @PostMapping("/list/enabled")
    public ApiResponse<List<PermissionDetailResponse>> enabledList() {
        return permissionService.listEnabled();
    }
}
