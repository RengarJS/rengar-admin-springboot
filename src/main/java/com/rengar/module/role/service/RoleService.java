package com.rengar.module.role.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.dto.BasePageResponse;
import com.rengar.common.exception.BusinessException;
import com.rengar.common.response.ApiResponse;
import com.rengar.common.response.ResponseUtil;
import com.rengar.common.util.PageUtil;
import com.rengar.module.role.dto.RoleAddRequest;
import com.rengar.module.role.dto.RoleApiItem;
import com.rengar.module.role.dto.RoleConfigApiRequest;
import com.rengar.module.role.dto.RoleConfigMenuRequest;
import com.rengar.module.role.dto.RoleDetailResponse;
import com.rengar.module.role.dto.RoleEditRequest;
import com.rengar.module.role.dto.RoleListPageRequest;
import com.rengar.module.role.entity.Role;
import com.rengar.module.role.entity.RoleApi;
import com.rengar.module.role.entity.RoleMenu;
import com.rengar.module.role.mapper.RoleApiMapper;
import com.rengar.module.role.mapper.RoleMapper;
import com.rengar.module.role.mapper.RoleMenuMapper;
import com.rengar.module.user.entity.UserRole;
import com.rengar.module.user.mapper.UserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 角色管理业务服务（与 rengar-admin-fastapi app/services/role.py 1:1 一致）
 */
@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleMapper roleMapper;
    private final RoleMenuMapper roleMenuMapper;
    private final RoleApiMapper roleApiMapper;
    private final UserRoleMapper userRoleMapper;

    public ApiResponse<Boolean> add(RoleAddRequest data) {
        Long existingCount = roleMapper.selectCount(
                new LambdaQueryWrapper<Role>().eq(Role::getName, data.getName())
        );
        if (existingCount != null && existingCount > 0) {
            throw BusinessException.badRequest("角色名称已存在");
        }

        Role role = new Role();
        role.setName(data.getName());
        role.setStatus(data.getStatus() != null ? data.getStatus() : StatusEnum.ENABLED);
        role.setSort(data.getSort() != null ? data.getSort() : 1);
        role.setIsAdmin(false);
        roleMapper.insert(role);

        return ResponseUtil.success(true);
    }

    public ApiResponse<Boolean> update(RoleEditRequest data) {
        Role role = roleMapper.selectById(data.getId());
        if (role == null) {
            throw BusinessException.notFound("角色不存在");
        }

        if (Boolean.TRUE.equals(role.getIsAdmin())) {
            throw BusinessException.badRequest("不能修改管理员角色");
        }

        Long existingCount = roleMapper.selectCount(
                new LambdaQueryWrapper<Role>()
                        .eq(Role::getName, data.getName())
                        .ne(Role::getId, data.getId())
        );
        if (existingCount != null && existingCount > 0) {
            throw BusinessException.badRequest("角色名称已存在");
        }

        role.setName(data.getName());
        role.setStatus(data.getStatus() != null ? data.getStatus() : StatusEnum.ENABLED);
        role.setSort(data.getSort() != null ? data.getSort() : 1);
        roleMapper.updateById(role);

        return ResponseUtil.success(true);
    }

    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<Boolean> remove(Integer id) {
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw BusinessException.notFound("角色不存在");
        }

        if (Boolean.TRUE.equals(role.getIsAdmin())) {
            throw BusinessException.badRequest("不能删除管理员角色");
        }

        roleMenuMapper.delete(new LambdaQueryWrapper<RoleMenu>().eq(RoleMenu::getRoleId, id));
        roleApiMapper.delete(new LambdaQueryWrapper<RoleApi>().eq(RoleApi::getRoleId, id));
        userRoleMapper.delete(new LambdaQueryWrapper<UserRole>().eq(UserRole::getRoleId, id));
        roleMapper.deleteById(id);
        return ResponseUtil.success(true);
    }

    public ApiResponse<BasePageResponse<RoleDetailResponse>> listPage(RoleListPageRequest pageRequest) {
        LambdaQueryWrapper<Role> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(pageRequest.getName())) {
            wrapper.like(Role::getName, pageRequest.getName());
        }
        wrapper.orderByAsc(Role::getId);

        Page<Role> page = roleMapper.selectPage(
                new Page<>(pageRequest.getCurrent(), pageRequest.getSize()),
                wrapper
        );
        return ResponseUtil.success(PageUtil.toPageResponse(page, RoleDetailResponse::fromEntity));
    }

    public ApiResponse<List<RoleDetailResponse>> listEnabled() {
        List<Role> roles = roleMapper.selectList(
                new LambdaQueryWrapper<Role>()
                        .eq(Role::getStatus, StatusEnum.ENABLED)
                        .orderByAsc(Role::getSort)
        );
        List<RoleDetailResponse> responses = roles.stream()
                .map(RoleDetailResponse::fromEntity)
                .toList();
        return ResponseUtil.success(responses);
    }

    public ApiResponse<RoleDetailResponse> detail(Integer id) {
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw BusinessException.notFound("角色不存在");
        }
        return ResponseUtil.success(RoleDetailResponse.fromEntity(role));
    }

    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<Boolean> configMenu(RoleConfigMenuRequest data) {
        Role role = roleMapper.selectById(data.getId());
        if (role == null) {
            throw BusinessException.notFound("角色不存在");
        }

        if (Boolean.TRUE.equals(role.getIsAdmin())) {
            throw BusinessException.badRequest("管理员角色禁止修改");
        }

        roleMenuMapper.delete(new LambdaQueryWrapper<RoleMenu>().eq(RoleMenu::getRoleId, data.getId()));

        if (data.getMenuIds() != null && !data.getMenuIds().isEmpty()) {
            Set<Integer> uniqueMenuIds = new LinkedHashSet<>(data.getMenuIds());
            for (Integer menuId : uniqueMenuIds) {
                RoleMenu roleMenu = new RoleMenu();
                roleMenu.setRoleId(data.getId());
                roleMenu.setMenuId(menuId);
                roleMenuMapper.insert(roleMenu);
            }
        }

        return ResponseUtil.success(true);
    }

    public ApiResponse<List<Integer>> configDetail(Integer id) {
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw BusinessException.notFound("角色不存在");
        }

        List<Integer> menuIds = roleMenuMapper.selectList(
                        new LambdaQueryWrapper<RoleMenu>()
                                .select(RoleMenu::getMenuId)
                                .eq(RoleMenu::getRoleId, id)
                )
                .stream()
                .map(RoleMenu::getMenuId)
                .toList();

        return ResponseUtil.success(menuIds);
    }

    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<Boolean> configApis(RoleConfigApiRequest data) {
        Role role = roleMapper.selectById(data.getId());
        if (role == null) {
            throw BusinessException.notFound("角色不存在");
        }

        if (Boolean.TRUE.equals(role.getIsAdmin())) {
            throw BusinessException.badRequest("管理员角色禁止修改");
        }

        roleApiMapper.delete(new LambdaQueryWrapper<RoleApi>().eq(RoleApi::getRoleId, data.getId()));

        if (data.getApis() != null && !data.getApis().isEmpty()) {
            Set<String> seen = new LinkedHashSet<>();
            for (RoleApiItem item : data.getApis()) {
                String method = item.getMethod().trim().toUpperCase(Locale.ROOT);
                String path = item.getPath().trim();
                String dedupKey = method + ":" + path;
                if (!seen.add(dedupKey)) {
                    continue;
                }
                RoleApi roleApi = new RoleApi();
                roleApi.setRoleId(data.getId());
                roleApi.setApiMethod(method);
                roleApi.setApiPath(path);
                roleApiMapper.insert(roleApi);
            }
        }

        return ResponseUtil.success(true);
    }

    public ApiResponse<List<RoleApiItem>> configApisDetail(Integer id) {
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw BusinessException.notFound("角色不存在");
        }

        List<RoleApiItem> items = roleApiMapper.selectList(
                        new LambdaQueryWrapper<RoleApi>()
                                .eq(RoleApi::getRoleId, id)
                                .orderByAsc(RoleApi::getApiPath, RoleApi::getApiMethod)
                )
                .stream()
                .map(row -> new RoleApiItem(row.getApiMethod(), row.getApiPath()))
                .toList();

        return ResponseUtil.success(items);
    }
}
