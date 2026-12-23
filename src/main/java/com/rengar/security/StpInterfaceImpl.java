package com.rengar.security;

import cn.dev33.satoken.stp.StpInterface;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rengar.common.constant.AppConstants;
import com.rengar.common.constant.StatusEnum;
import com.rengar.module.menu.entity.Menu;
import com.rengar.module.menu.mapper.MenuMapper;
import com.rengar.module.permission.entity.Permission;
import com.rengar.module.permission.mapper.PermissionMapper;
import com.rengar.module.role.entity.Role;
import com.rengar.module.role.entity.RoleMenu;
import com.rengar.module.role.mapper.RoleMapper;
import com.rengar.module.role.mapper.RoleMenuMapper;
import com.rengar.module.user.entity.UserRole;
import com.rengar.module.user.mapper.UserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Sa-Token 权限与角色数据源实现（对接现有 RBAC 数据库表结构）
 */
@Component
@RequiredArgsConstructor
public class StpInterfaceImpl implements StpInterface {

    private final UserRoleMapper userRoleMapper;
    private final RoleMapper roleMapper;
    private final RoleMenuMapper roleMenuMapper;
    private final MenuMapper menuMapper;
    private final PermissionMapper permissionMapper;

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        Integer userId = Integer.valueOf(loginId.toString());
        List<Integer> userRoleIds = findUserRoleIds(userId);
        if (userRoleIds.isEmpty()) {
            return List.of();
        }

        // 超级管理员拥有全部接口权限
        if (hasAdminRole(userRoleIds)) {
            return List.of("*");
        }

        List<Integer> roleMenuIds = roleMenuMapper.selectList(
                        new LambdaQueryWrapper<RoleMenu>()
                                .select(RoleMenu::getMenuId)
                                .in(RoleMenu::getRoleId, userRoleIds)
                )
                .stream()
                .map(RoleMenu::getMenuId)
                .distinct()
                .toList();

        if (roleMenuIds.isEmpty()) {
            return List.of();
        }

        List<Integer> permissionIds = menuMapper.selectList(
                        new LambdaQueryWrapper<Menu>()
                                .select(Menu::getPermissionId)
                                .in(Menu::getId, roleMenuIds)
                                .isNotNull(Menu::getPermissionId)
                )
                .stream()
                .map(Menu::getPermissionId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        if (permissionIds.isEmpty()) {
            return List.of();
        }

        return permissionMapper.selectList(
                        new LambdaQueryWrapper<Permission>()
                                .select(Permission::getPath)
                                .in(Permission::getId, permissionIds)
                                .eq(Permission::getStatus, StatusEnum.ENABLED)
                )
                .stream()
                .map(Permission::getPath)
                .distinct()
                .toList();
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        Integer userId = Integer.valueOf(loginId.toString());
        List<Integer> userRoleIds = findUserRoleIds(userId);
        if (userRoleIds.isEmpty()) {
            return List.of();
        }

        List<Role> roles = roleMapper.selectList(
                new LambdaQueryWrapper<Role>().in(Role::getId, userRoleIds)
        );

        Set<String> roleCodes = new LinkedHashSet<>();
        for (Role role : roles) {
            roleCodes.add(String.valueOf(role.getId()));
            if (Boolean.TRUE.equals(role.getIsAdmin())) {
                roleCodes.add(AppConstants.ADMIN_ROLE_CODE);
            }
        }
        return new ArrayList<>(roleCodes);
    }

    private List<Integer> findUserRoleIds(Integer userId) {
        return userRoleMapper.selectList(
                        new LambdaQueryWrapper<UserRole>()
                                .select(UserRole::getRoleId)
                                .eq(UserRole::getUserId, userId)
                )
                .stream()
                .map(UserRole::getRoleId)
                .distinct()
                .toList();
    }

    private boolean hasAdminRole(List<Integer> roleIds) {
        Long adminCount = roleMapper.selectCount(
                new LambdaQueryWrapper<Role>()
                        .in(Role::getId, roleIds)
                        .eq(Role::getIsAdmin, true)
        );
        return adminCount != null && adminCount > 0;
    }
}
