package com.rengar.module.permission.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.dto.BasePageResponse;
import com.rengar.common.exception.BusinessException;
import com.rengar.common.response.ApiResponse;
import com.rengar.common.response.ResponseUtil;
import com.rengar.common.util.PageUtil;
import com.rengar.module.permission.dto.PermissionAddRequest;
import com.rengar.module.permission.dto.PermissionDetailResponse;
import com.rengar.module.permission.dto.PermissionEditRequest;
import com.rengar.module.permission.dto.PermissionListPageRequest;
import com.rengar.module.permission.entity.Permission;
import com.rengar.module.permission.mapper.PermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 权限管理业务服务（与 rengar-admin-fastapi app/services/permission.py 1:1 一致）
 */
@Service
@RequiredArgsConstructor
public class PermissionService {

    private final PermissionMapper permissionMapper;

    public ApiResponse<Boolean> create(PermissionAddRequest data) {
        Long existingCount = permissionMapper.selectCount(
                new LambdaQueryWrapper<Permission>().eq(Permission::getPath, data.getPath())
        );
        if (existingCount != null && existingCount > 0) {
            throw BusinessException.badRequest("路径 '" + data.getPath() + "' 已存在");
        }

        Permission permission = new Permission();
        permission.setName(data.getName());
        permission.setPath(data.getPath());
        permission.setStatus(data.getStatus() != null ? data.getStatus() : StatusEnum.ENABLED);
        permissionMapper.insert(permission);

        return ResponseUtil.success(true);
    }

    public ApiResponse<Boolean> update(PermissionEditRequest data) {
        Permission permission = permissionMapper.selectById(data.getId());
        if (permission == null) {
            throw BusinessException.notFound("权限不存在");
        }

        Long existingCount = permissionMapper.selectCount(
                new LambdaQueryWrapper<Permission>()
                        .eq(Permission::getPath, data.getPath())
                        .ne(Permission::getId, data.getId())
        );
        if (existingCount != null && existingCount > 0) {
            throw BusinessException.badRequest("路径 '" + data.getPath() + "' 已存在");
        }

        permission.setName(data.getName());
        permission.setPath(data.getPath());
        permission.setStatus(data.getStatus() != null ? data.getStatus() : StatusEnum.ENABLED);
        permissionMapper.updateById(permission);

        return ResponseUtil.success(true);
    }

    public ApiResponse<Boolean> remove(Integer id) {
        Permission permission = permissionMapper.selectById(id);
        if (permission == null) {
            throw BusinessException.notFound("权限不存在");
        }

        permissionMapper.deleteById(id);
        return ResponseUtil.success(true);
    }

    public ApiResponse<PermissionDetailResponse> detail(Integer id) {
        Permission permission = permissionMapper.selectById(id);
        if (permission == null) {
            throw BusinessException.notFound("权限不存在");
        }
        return ResponseUtil.success(PermissionDetailResponse.fromEntity(permission));
    }

    public ApiResponse<BasePageResponse<PermissionDetailResponse>> listPage(PermissionListPageRequest pageRequest) {
        LambdaQueryWrapper<Permission> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(pageRequest.getName())) {
            wrapper.like(Permission::getName, pageRequest.getName());
        }
        if (StringUtils.hasText(pageRequest.getPath())) {
            wrapper.like(Permission::getPath, pageRequest.getPath());
        }
        if (pageRequest.getStatus() != null) {
            wrapper.eq(Permission::getStatus, pageRequest.getStatus());
        }
        wrapper.orderByAsc(Permission::getId);

        Page<Permission> page = permissionMapper.selectPage(
                new Page<>(pageRequest.getCurrent(), pageRequest.getSize()),
                wrapper
        );
        return ResponseUtil.success(PageUtil.toPageResponse(page, PermissionDetailResponse::fromEntity));
    }

    public ApiResponse<List<PermissionDetailResponse>> listEnabled() {
        List<Permission> permissions = permissionMapper.selectList(
                new LambdaQueryWrapper<Permission>().eq(Permission::getStatus, StatusEnum.ENABLED)
        );
        List<PermissionDetailResponse> responses = permissions.stream()
                .map(PermissionDetailResponse::fromEntity)
                .toList();
        return ResponseUtil.success(responses);
    }
}
