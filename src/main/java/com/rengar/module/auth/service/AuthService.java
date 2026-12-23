package com.rengar.module.auth.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rengar.common.constant.AppConstants;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.exception.BusinessException;
import com.rengar.common.response.ApiResponse;
import com.rengar.common.response.ResponseUtil;
import com.rengar.common.util.PasswordUtil;
import com.rengar.module.auth.dto.AuthDetailResponse;
import com.rengar.module.auth.dto.AuthLoginRequest;
import com.rengar.module.auth.dto.AuthLoginResponse;
import com.rengar.module.auth.dto.AuthPasswordRequest;
import com.rengar.module.captcha.service.CaptchaService;
import com.rengar.module.menu.entity.Menu;
import com.rengar.module.menu.mapper.MenuMapper;
import com.rengar.module.role.entity.Role;
import com.rengar.module.role.entity.RoleMenu;
import com.rengar.module.role.mapper.RoleMapper;
import com.rengar.module.role.mapper.RoleMenuMapper;
import com.rengar.module.user.entity.User;
import com.rengar.module.user.entity.UserRole;
import com.rengar.module.user.mapper.UserMapper;
import com.rengar.module.user.mapper.UserRoleMapper;
import com.rengar.security.UserInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 授权认证业务服务（基于 Sa-Token 1.46.0，与 rengar-admin-fastapi 1:1 接口契约一致）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final RoleMapper roleMapper;
    private final RoleMenuMapper roleMenuMapper;
    private final MenuMapper menuMapper;
    private final CaptchaService captchaService;
    private final StringRedisTemplate redisTemplate;

    public ApiResponse<AuthLoginResponse> login(AuthLoginRequest data) {
        try {
            captchaService.verifyCaptcha(data.getCaptchaId(), data.getCaptchaCode());
        } catch (BusinessException ex) {
            throw BusinessException.badRequest("验证码错误");
        }

        User user = verifyUser(data.getUsername(), data.getPassword());
        if (user == null) {
            throw BusinessException.badRequest("用户名或密码错误");
        }

        if (user.getStatus() == StatusEnum.DISABLED) {
            throw BusinessException.badRequest("用户已被禁用，无法登录");
        }

        StpUtil.login(
                user.getId(),
                new SaLoginParameter().setExtra(AppConstants.EXTRA_USERNAME, user.getUsername())
        );
        String token = StpUtil.getTokenValue();
        return ResponseUtil.success(new AuthLoginResponse(token));
    }

    public ApiResponse<AuthDetailResponse> detail(UserInfo currentUser) {
        User user = userMapper.selectById(currentUser.id());
        if (user == null) {
            throw BusinessException.unauthorized("用户不存在");
        }

        List<String> menuCodes = new ArrayList<>();

        List<Integer> userRoleIds = userRoleMapper.selectList(
                        new LambdaQueryWrapper<UserRole>()
                                .select(UserRole::getRoleId)
                                .eq(UserRole::getUserId, user.getId())
                )
                .stream()
                .map(UserRole::getRoleId)
                .toList();

        boolean isAdmin = false;
        if (!userRoleIds.isEmpty()) {
            Long adminCount = roleMapper.selectCount(
                    new LambdaQueryWrapper<Role>()
                            .eq(Role::getIsAdmin, true)
                            .eq(Role::getStatus, StatusEnum.ENABLED)
                            .in(Role::getId, userRoleIds)
            );
            isAdmin = adminCount != null && adminCount > 0;
        }

        if (isAdmin) {
            List<Menu> allEnabledMenus = menuMapper.selectList(
                    new LambdaQueryWrapper<Menu>()
                            .select(Menu::getCode)
                            .eq(Menu::getStatus, StatusEnum.ENABLED)
            );
            menuCodes = new ArrayList<>(new LinkedHashSet<>(
                    allEnabledMenus.stream().map(Menu::getCode).toList()
            ));
        } else if (!userRoleIds.isEmpty()) {
            List<Integer> menuIds = roleMenuMapper.selectList(
                            new LambdaQueryWrapper<RoleMenu>()
                                    .select(RoleMenu::getMenuId)
                                    .in(RoleMenu::getRoleId, userRoleIds)
                    )
                    .stream()
                    .map(RoleMenu::getMenuId)
                    .toList();

            if (!menuIds.isEmpty()) {
                List<Menu> menus = menuMapper.selectList(
                        new LambdaQueryWrapper<Menu>()
                                .select(Menu::getCode)
                                .in(Menu::getId, menuIds)
                );
                menuCodes = new ArrayList<>(new LinkedHashSet<>(
                        menus.stream().map(Menu::getCode).toList()
                ));
            }
        }

        return ResponseUtil.success(new AuthDetailResponse(user.getId(), user.getUsername(), menuCodes));
    }

    public ApiResponse<Boolean> logout(UserInfo currentUser) {
        // 使用户所有端令牌全部失效（与 FastAPI invalidate_tokens 行为一致）
        StpUtil.logout(currentUser.id());
        return ResponseUtil.success(true);
    }

    public ApiResponse<Boolean> changePassword(AuthPasswordRequest data, UserInfo currentUser) {
        User user = userMapper.selectById(currentUser.id());
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }

        if (!PasswordUtil.verify(data.getOldPassword(), user.getPassword())) {
            throw BusinessException.badRequest("原密码错误");
        }

        user.setPassword(PasswordUtil.hash(data.getNewPassword()));
        userMapper.updateById(user);

        // 密码变更后强制注销所有已签发令牌
        StpUtil.logout(user.getId());

        try {
            redisTemplate.delete(AppConstants.REDIS_USER_DETAIL_PREFIX + user.getId());
        } catch (Exception ex) {
            log.debug("Failed to delete user_detail cache for userId={}: {}", user.getId(), ex.getMessage());
        }

        return ResponseUtil.success(true);
    }

    private User verifyUser(String username, String password) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>()
                        .eq(User::getUsername, username)
                        .last("LIMIT 1")
        );
        if (user == null) {
            return null;
        }
        if (!PasswordUtil.verify(password, user.getPassword())) {
            return null;
        }
        return user;
    }
}
