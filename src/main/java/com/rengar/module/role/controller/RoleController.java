package com.rengar.module.role.controller;

import com.rengar.common.dto.BasePageResponse;
import com.rengar.common.dto.BasePrimaryKeyRequest;
import com.rengar.common.response.ApiResponse;
import com.rengar.module.role.dto.RoleAddRequest;
import com.rengar.module.role.dto.RoleApiItem;
import com.rengar.module.role.dto.RoleConfigApiRequest;
import com.rengar.module.role.dto.RoleConfigMenuRequest;
import com.rengar.module.role.dto.RoleDetailResponse;
import com.rengar.module.role.dto.RoleEditRequest;
import com.rengar.module.role.dto.RoleListPageRequest;
import com.rengar.module.role.service.RoleService;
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
 * 角色管理接口
 */
@Tag(name = "角色")
@RestController
@RequestMapping("/role")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    @Operation(summary = "新增角色")
    @PostMapping("/add")
    public ApiResponse<Boolean> add(@Valid @RequestBody RoleAddRequest request) {
        return roleService.add(request);
    }

    @Operation(summary = "角色列表")
    @PostMapping("/list/page")
    public ApiResponse<BasePageResponse<RoleDetailResponse>> listPage(@Valid @RequestBody RoleListPageRequest request) {
        return roleService.listPage(request);
    }

    @Operation(summary = "获取已启用角色列表")
    @PostMapping("/list/enabled")
    public ApiResponse<List<RoleDetailResponse>> listEnabled() {
        return roleService.listEnabled();
    }

    @Operation(summary = "角色配置菜单")
    @PostMapping("/config")
    public ApiResponse<Boolean> configRoleMenu(@Valid @RequestBody RoleConfigMenuRequest request) {
        return roleService.configMenu(request);
    }

    @Operation(summary = "获取角色配置详情")
    @PostMapping("/config/detail")
    public ApiResponse<List<Integer>> getRoleConfigDetail(@Valid @RequestBody BasePrimaryKeyRequest request) {
        return roleService.configDetail(request.getId());
    }

    @Operation(summary = "角色配置接口")
    @PostMapping("/api/config")
    public ApiResponse<Boolean> configRoleApis(@Valid @RequestBody RoleConfigApiRequest request) {
        return roleService.configApis(request);
    }

    @Operation(summary = "获取角色接口配置详情")
    @PostMapping("/api/config/detail")
    public ApiResponse<List<RoleApiItem>> getRoleApiConfigDetail(@Valid @RequestBody BasePrimaryKeyRequest request) {
        return roleService.configApisDetail(request.getId());
    }

    @Operation(summary = "角色详情")
    @PostMapping("/detail")
    public ApiResponse<RoleDetailResponse> detail(@Valid @RequestBody BasePrimaryKeyRequest request) {
        return roleService.detail(request.getId());
    }

    @Operation(summary = "更新角色")
    @PostMapping("/edit")
    public ApiResponse<Boolean> update(@Valid @RequestBody RoleEditRequest request) {
        return roleService.update(request);
    }

    @Operation(summary = "删除角色")
    @PostMapping("/delete")
    public ApiResponse<Boolean> remove(@Valid @RequestBody BasePrimaryKeyRequest request) {
        return roleService.remove(request.getId());
    }
}
