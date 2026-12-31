package com.rengar.module.user.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.dto.BasePageResponse;
import com.rengar.common.exception.BusinessException;
import com.rengar.common.response.ApiResponse;
import com.rengar.common.response.ResponseUtil;
import com.rengar.common.util.PageUtil;
import com.rengar.common.util.PasswordUtil;
import com.rengar.module.auth.service.PasswordCryptoService;
import com.rengar.module.user.dto.UserAddRequest;
import com.rengar.module.user.dto.UserDetailResponse;
import com.rengar.module.user.dto.UserEditRequest;
import com.rengar.module.user.dto.UserListPageRequest;
import com.rengar.module.user.dto.UserPageListItem;
import com.rengar.module.user.dto.UserPasswordRequest;
import com.rengar.module.user.entity.User;
import com.rengar.module.user.entity.UserRole;
import com.rengar.module.user.mapper.UserMapper;
import com.rengar.module.user.mapper.UserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 用户管理业务服务（与 rengar-admin-fastapi app/services/user.py 1:1 一致）
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final PasswordCryptoService passwordCryptoService;

    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<Boolean> create(UserAddRequest data) {
        Long existingCount = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, data.getUsername())
        );
        if (existingCount != null && existingCount > 0) {
            throw BusinessException.badRequest("用户名已存在");
        }

        String plainPassword = passwordCryptoService.decryptPassword(data.getPassword(), 6, 128, "密码");

        User user = new User();
        user.setUsername(data.getUsername());
        user.setPassword(PasswordUtil.hash(plainPassword));
        user.setStatus(data.getStatus() != null ? data.getStatus() : StatusEnum.ENABLED);
        userMapper.insert(user);

        if (data.getRoleIds() != null && !data.getRoleIds().isEmpty()) {
            for (Integer roleId : data.getRoleIds()) {
                UserRole userRole = new UserRole();
                userRole.setUserId(user.getId());
                userRole.setRoleId(roleId);
                userRoleMapper.insert(userRole);
            }
        }

        return ResponseUtil.success(true);
    }

    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<Boolean> update(UserEditRequest data) {
        User user = userMapper.selectById(data.getId());
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }

        boolean shouldInvalidateTokens =
                user.getStatus() == StatusEnum.ENABLED && data.getStatus() == StatusEnum.DISABLED;

        // 仅更新状态（不更新用户名与密码，与 FastAPI 保持一致）
        if (data.getStatus() != null) {
            user.setStatus(data.getStatus());
        }
        userMapper.updateById(user);

        // 重建用户角色关联
        userRoleMapper.delete(new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, data.getId()));
        if (data.getRoleIds() != null && !data.getRoleIds().isEmpty()) {
            for (Integer roleId : data.getRoleIds()) {
                UserRole userRole = new UserRole();
                userRole.setUserId(user.getId());
                userRole.setRoleId(roleId);
                userRoleMapper.insert(userRole);
            }
        }

        if (shouldInvalidateTokens) {
            StpUtil.logout(user.getId());
        }

        return ResponseUtil.success(true);
    }

    public ApiResponse<Boolean> changePassword(UserPasswordRequest data) {
        User user = userMapper.selectById(data.getId());
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }

        String newPassword = passwordCryptoService.decryptPassword(data.getNewPassword(), 6, 128, "新密码");
        String confirmPassword = passwordCryptoService.decryptPassword(data.getConfirmPassword(), 6, 128, "确认密码");
        if (!newPassword.equals(confirmPassword)) {
            throw BusinessException.badRequest("两次输入的密码不一致");
        }

        user.setPassword(PasswordUtil.hash(newPassword));
        userMapper.updateById(user);

        StpUtil.logout(user.getId());
        return ResponseUtil.success(true);
    }

    public ApiResponse<Boolean> remove(Integer id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }

        userMapper.deleteById(id);
        StpUtil.logout(id);
        return ResponseUtil.success(true);
    }

    public ApiResponse<BasePageResponse<UserPageListItem>> listPage(UserListPageRequest pageRequest) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(pageRequest.getUsername())) {
            wrapper.like(User::getUsername, pageRequest.getUsername());
        }
        wrapper.orderByAsc(User::getId);

        Page<User> page = userMapper.selectPage(
                new Page<>(pageRequest.getCurrent(), pageRequest.getSize()),
                wrapper
        );
        return ResponseUtil.success(PageUtil.toPageResponse(page, UserPageListItem::fromEntity));
    }

    public ApiResponse<UserDetailResponse> detail(Integer id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }

        List<Integer> roleIds = userRoleMapper.selectList(
                        new LambdaQueryWrapper<UserRole>()
                                .select(UserRole::getRoleId)
                                .eq(UserRole::getUserId, id)
                )
                .stream()
                .map(UserRole::getRoleId)
                .toList();

        return ResponseUtil.success(UserDetailResponse.fromEntity(user, roleIds));
    }
}
