package com.rengar.security;

import cn.dev33.satoken.stp.StpInterface;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rengar.common.constant.AppConstants;
import com.rengar.common.constant.StatusEnum;
import com.rengar.module.role.entity.Role;
import com.rengar.module.role.entity.RoleApi;
import com.rengar.module.role.mapper.RoleApiMapper;
import com.rengar.module.role.mapper.RoleMapper;
import com.rengar.module.user.entity.UserRole;
import com.rengar.module.user.mapper.UserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Sa-Token 角色与接口权限数据源实现（基于启用角色 -> roles_apis 的 method + path 绑定）
 */
@Component
@RequiredArgsConstructor
public class StpInterfaceImpl implements StpInterface {

    private final UserRoleMapper userRoleMapper;
    private final RoleMapper roleMapper;
    private final RoleApiMapper roleApiMapper;

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        Integer userId = Integer.valueOf(loginId.toString());
        List<Role> enabledRoles = findEnabledRoles(userId);
        if (enabledRoles.isEmpty()) {
            return List.of();
        }

        if (enabledRoles.stream().anyMatch(role -> Boolean.TRUE.equals(role.getIsAdmin()))) {
            return List.of("*");
        }

        List<Integer> enabledRoleIds = enabledRoles.stream().map(Role::getId).toList();
        return roleApiMapper.selectList(
                        new LambdaQueryWrapper<RoleApi>()
                                .in(RoleApi::getRoleId, enabledRoleIds)
                )
                .stream()
                .map(row -> row.getApiMethod().toUpperCase(Locale.ROOT) + ":" + row.getApiPath())
                .distinct()
                .toList();
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        Integer userId = Integer.valueOf(loginId.toString());
        List<Role> enabledRoles = findEnabledRoles(userId);
        if (enabledRoles.isEmpty()) {
            return List.of();
        }

        Set<String> roleCodes = new LinkedHashSet<>();
        for (Role role : enabledRoles) {
            roleCodes.add(String.valueOf(role.getId()));
            if (Boolean.TRUE.equals(role.getIsAdmin())) {
                roleCodes.add(AppConstants.ADMIN_ROLE_CODE);
            }
        }
        return new ArrayList<>(roleCodes);
    }

    private List<Role> findEnabledRoles(Integer userId) {
        List<Integer> userRoleIds = userRoleMapper.selectList(
                        new LambdaQueryWrapper<UserRole>()
                                .select(UserRole::getRoleId)
                                .eq(UserRole::getUserId, userId)
                )
                .stream()
                .map(UserRole::getRoleId)
                .distinct()
                .toList();
        if (userRoleIds.isEmpty()) {
            return List.of();
        }
        return roleMapper.selectList(
                new LambdaQueryWrapper<Role>()
                        .in(Role::getId, userRoleIds)
                        .eq(Role::getStatus, StatusEnum.ENABLED)
        );
    }
}
