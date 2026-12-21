package com.rengar.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rengar.common.constant.AppConstants;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.exception.BusinessException;
import com.rengar.module.menu.entity.Menu;
import com.rengar.module.menu.mapper.MenuMapper;
import com.rengar.module.permission.entity.Permission;
import com.rengar.module.permission.mapper.PermissionMapper;
import com.rengar.module.role.entity.Role;
import com.rengar.module.role.entity.RoleMenu;
import com.rengar.module.role.mapper.RoleMapper;
import com.rengar.module.role.mapper.RoleMenuMapper;
import com.rengar.module.user.entity.User;
import com.rengar.module.user.entity.UserRole;
import com.rengar.module.user.mapper.UserMapper;
import com.rengar.module.user.mapper.UserRoleMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;

/**
 * JWT 身份认证与 RBAC 路由权限拦截器（与 rengar-admin-fastapi app/deps/auth.py 1:1 一致）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";

    private final TokenService tokenService;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final RoleMapper roleMapper;
    private final RoleMenuMapper roleMenuMapper;
    private final MenuMapper menuMapper;
    private final PermissionMapper permissionMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        // 仅拦截本项目业务模块 Controller（放行 Swagger / OpenAPI / Spring 内置端点）
        String controllerPackage = handlerMethod.getBeanType().getPackageName();
        if (!controllerPackage.startsWith("com.rengar.module")) {
            return true;
        }

        if (isPublic(handlerMethod)) {
            return true;
        }

        UserInfo currentUser = authenticate(request);
        request.setAttribute(AppConstants.CURRENT_USER_ATTRIBUTE, currentUser);

        if (isSkipPermission(handlerMethod)) {
            return true;
        }

        checkPermission(request, currentUser);
        return true;
    }

    private boolean isPublic(HandlerMethod handlerMethod) {
        return handlerMethod.hasMethodAnnotation(Public.class)
                || handlerMethod.getBeanType().isAnnotationPresent(Public.class);
    }

    private boolean isSkipPermission(HandlerMethod handlerMethod) {
        return handlerMethod.hasMethodAnnotation(SkipPermission.class)
                || handlerMethod.getBeanType().isAnnotationPresent(SkipPermission.class);
    }

    private UserInfo authenticate(HttpServletRequest request) {
        String token = extractBearerToken(request);
        if (!StringUtils.hasText(token)) {
            throw BusinessException.unauthorized("无效的认证凭证");
        }

        String userInfoKey = AppConstants.REDIS_USER_INFO_PREFIX + token;
        String cachedUserInfo = safeGet(userInfoKey);
        if (StringUtils.hasText(cachedUserInfo)) {
            try {
                TokenPayload cached = objectMapper.readValue(cachedUserInfo, TokenPayload.class);
                if (cached != null && cached.id() != null && cached.username() != null) {
                    return new UserInfo(cached.id(), cached.username(), token);
                }
            } catch (Exception ex) {
                log.debug("Failed to parse cached user_info: {}", ex.getMessage());
            }
        }

        TokenPayload payload = tokenService.verifyToken(token);
        if (payload == null) {
            throw BusinessException.unauthorized("无效的认证凭证");
        }

        User user = userMapper.selectById(payload.id());
        if (user == null) {
            throw BusinessException.unauthorized("用户不存在");
        }
        if (user.getStatus() == StatusEnum.DISABLED) {
            throw BusinessException.unauthorized("用户已被禁用");
        }

        try {
            String json = objectMapper.writeValueAsString(payload);
            safeSet(userInfoKey, json, AppConstants.USER_INFO_EXPIRE_SECONDS);
        } catch (Exception ex) {
            log.debug("Failed to cache user_info: {}", ex.getMessage());
        }

        return new UserInfo(payload.id(), payload.username(), token);
    }

    private void checkPermission(HttpServletRequest request, UserInfo currentUser) {
        String permissionPath = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (!StringUtils.hasText(permissionPath)) {
            return;
        }

        String permissionCacheKey = AppConstants.REDIS_USER_PERMISSION_PREFIX + currentUser.id() + ":" + permissionPath;
        String cachedResult = safeGet(permissionCacheKey);
        if ("allowed".equals(cachedResult)) {
            return;
        }
        if ("denied".equals(cachedResult)) {
            throw BusinessException.forbidden("用户无权限访问该功能");
        }

        List<Integer> userRoleIds = userRoleMapper.selectList(
                        new LambdaQueryWrapper<UserRole>()
                                .select(UserRole::getRoleId)
                                .eq(UserRole::getUserId, currentUser.id())
                )
                .stream()
                .map(UserRole::getRoleId)
                .toList();

        // 超级管理员拥有所有权限，直接放行
        if (!userRoleIds.isEmpty()) {
            Long adminCount = roleMapper.selectCount(
                    new LambdaQueryWrapper<Role>()
                            .in(Role::getId, userRoleIds)
                            .eq(Role::getIsAdmin, true)
            );
            if (adminCount != null && adminCount > 0) {
                return;
            }
        }

        Permission permission = permissionMapper.selectOne(
                new LambdaQueryWrapper<Permission>()
                        .eq(Permission::getPath, permissionPath)
                        .last("LIMIT 1")
        );

        // 仅当权限表存在该路径定义时校验权限（与 FastAPI 保持一致）
        if (permission == null) {
            return;
        }

        if (permission.getStatus() == StatusEnum.DISABLED) {
            cachePermissionResult(permissionCacheKey, "denied");
            throw BusinessException.forbidden("该功能已被禁用");
        }

        if (userRoleIds.isEmpty()) {
            cachePermissionResult(permissionCacheKey, "denied");
            throw BusinessException.forbidden("用户未分配角色，无权限访问");
        }

        List<Integer> roleMenuIds = roleMenuMapper.selectList(
                        new LambdaQueryWrapper<RoleMenu>()
                                .select(RoleMenu::getMenuId)
                                .in(RoleMenu::getRoleId, userRoleIds)
                )
                .stream()
                .map(RoleMenu::getMenuId)
                .toList();

        if (roleMenuIds.isEmpty()) {
            cachePermissionResult(permissionCacheKey, "denied");
            throw BusinessException.forbidden("用户角色未分配菜单权限");
        }

        Long matchedMenuCount = menuMapper.selectCount(
                new LambdaQueryWrapper<Menu>()
                        .in(Menu::getId, roleMenuIds)
                        .eq(Menu::getPermissionId, permission.getId())
        );

        if (matchedMenuCount == null || matchedMenuCount == 0) {
            cachePermissionResult(permissionCacheKey, "denied");
            throw BusinessException.forbidden("用户无权限访问该功能");
        }

        cachePermissionResult(permissionCacheKey, "allowed");
    }

    private String extractBearerToken(HttpServletRequest request) {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(authHeader)) {
            return null;
        }
        if (authHeader.length() > BEARER_PREFIX.length()
                && authHeader.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            return authHeader.substring(BEARER_PREFIX.length()).trim();
        }
        return null;
    }

    private void cachePermissionResult(String key, String result) {
        safeSet(key, result, AppConstants.USER_PERMISSION_EXPIRE_SECONDS);
    }

    private String safeGet(String key) {
        try {
            return redisTemplate.opsForValue().get(key);
        } catch (Exception ex) {
            log.error("Redis GET操作失败: key={}, error={}", key, ex.getMessage());
            return null;
        }
    }

    private void safeSet(String key, String value, long expireSeconds) {
        try {
            redisTemplate.opsForValue().set(key, value, Duration.ofSeconds(expireSeconds));
        } catch (Exception ex) {
            log.error("Redis SET操作失败: key={}, error={}", key, ex.getMessage());
        }
    }
}
