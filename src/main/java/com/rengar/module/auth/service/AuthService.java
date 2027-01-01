package com.rengar.module.auth.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.exception.BusinessException;
import com.rengar.common.response.ApiResponse;
import com.rengar.common.response.ResponseUtil;
import com.rengar.common.util.PasswordUtil;
import com.rengar.module.auth.dto.AuthDetailResponse;
import com.rengar.module.auth.dto.AuthLoginRequest;
import com.rengar.module.auth.dto.AuthLoginResponse;
import com.rengar.module.auth.dto.AuthPasswordRequest;
import com.rengar.module.auth.dto.AuthPublicKeyResponse;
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
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 授权认证业务服务（基于 Sa-Token 1.46.0，与 rengar-admin-fastapi 1:1 接口契约一致）
 */
@Service
@RequiredArgsConstructor
public class AuthService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final RoleMapper roleMapper;
    private final RoleMenuMapper roleMenuMapper;
    private final MenuMapper menuMapper;
    private final CaptchaService captchaService;
    private final PasswordCryptoService passwordCryptoService;

    public ApiResponse<AuthPublicKeyResponse> getPublicKey() {
        return ResponseUtil.success(new AuthPublicKeyResponse(passwordCryptoService.getPublicKey()));
    }

    public ApiResponse<AuthLoginResponse> login(AuthLoginRequest data) {
        try {
            captchaService.consumeCaptchaToken(data.getCaptchaToken());
        } catch (BusinessException ex) {
            throw BusinessException.badRequest("验证码已失效，请重新验证");
        }

        String plainPassword = passwordCryptoService.decryptPassword(data.getPassword(), 6, 24, "密码");
        User user = verifyUser(data.getUsername(), plainPassword);
        if (user == null) {
            throw BusinessException.badRequest("用户名或密码错误");
        }

        if (user.getStatus() == StatusEnum.DISABLED) {
            throw BusinessException.badRequest("用户已被禁用，无法登录");
        }

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        StpUtil.login(
                user.getId(),
                new SaLoginParameter().setToken(HexFormat.of().formatHex(bytes))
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

        List<Role> enabledRoles = userRoleIds.isEmpty()
                ? List.of()
                : roleMapper.selectList(
                        new LambdaQueryWrapper<Role>()
                                .eq(Role::getStatus, StatusEnum.ENABLED)
                                .in(Role::getId, userRoleIds)
                );

        boolean isAdmin = enabledRoles.stream().anyMatch(role -> Boolean.TRUE.equals(role.getIsAdmin()));

        if (isAdmin) {
            List<Menu> allEnabledMenus = menuMapper.selectList(
                    new LambdaQueryWrapper<Menu>()
                            .select(Menu::getCode)
                            .eq(Menu::getStatus, StatusEnum.ENABLED)
            );
            menuCodes = new ArrayList<>(new LinkedHashSet<>(
                    allEnabledMenus.stream().map(Menu::getCode).toList()
            ));
        } else if (!enabledRoles.isEmpty()) {
            List<Integer> enabledRoleIds = enabledRoles.stream().map(Role::getId).toList();
            List<Integer> menuIds = roleMenuMapper.selectList(
                            new LambdaQueryWrapper<RoleMenu>()
                                    .select(RoleMenu::getMenuId)
                                    .in(RoleMenu::getRoleId, enabledRoleIds)
                    )
                    .stream()
                    .map(RoleMenu::getMenuId)
                    .toList();

            if (!menuIds.isEmpty()) {
                List<Menu> menus = menuMapper.selectList(
                        new LambdaQueryWrapper<Menu>()
                                .select(Menu::getCode)
                                .in(Menu::getId, menuIds)
                                .eq(Menu::getStatus, StatusEnum.ENABLED)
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

        String oldPassword = passwordCryptoService.decryptPassword(data.getOldPassword(), 6, 24, "旧密码");
        String newPassword = passwordCryptoService.decryptPassword(data.getNewPassword(), 6, 24, "新密码");

        if (!PasswordUtil.verify(oldPassword, user.getPassword())) {
            throw BusinessException.badRequest("原密码错误");
        }

        user.setPassword(PasswordUtil.hash(newPassword));
        userMapper.updateById(user);

        // 密码变更后强制注销所有已签发令牌
        StpUtil.logout(user.getId());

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
