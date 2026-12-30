package com.rengar.config;

import cn.dev33.satoken.config.SaTokenConfig;
import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.jwt.StpLogicJwtForSimple;
import cn.dev33.satoken.router.SaHttpMethod;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpLogic;
import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rengar.common.constant.AppConstants;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.exception.BusinessException;
import com.rengar.module.api.entity.Api;
import com.rengar.module.api.mapper.ApiMapper;
import com.rengar.module.user.entity.User;
import com.rengar.module.user.mapper.UserMapper;
import com.rengar.security.CurrentUserArgumentResolver;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;
import java.util.Locale;

/**
 * Sa-Token 1.46.0 核心配置（JWT Simple 模式 + Redis 会话持久化 + 基于 method + path 的默认拒绝 RBAC 鉴权）
 */
@Configuration
@RequiredArgsConstructor
public class SaTokenConfigure implements WebMvcConfigurer {

    private final SaTokenConfig saTokenConfig;
    private final JwtProperties jwtProperties;
    private final UserMapper userMapper;
    private final ApiMapper apiMapper;
    private final CurrentUserArgumentResolver currentUserArgumentResolver;

    /**
     * 同步原有环境变量 TOKEN_EXPIRE_MINUTES 到 Sa-Token timeout（单位：秒）
     */
    @PostConstruct
    public void syncSaTokenTimeout() {
        if (jwtProperties.getExpireMinutes() > 0) {
            saTokenConfig.setTimeout(jwtProperties.getExpireMinutes() * 60L);
        }
    }

    /**
     * 启用 Sa-Token JWT Simple 模式：令牌采用标准 JWT，登录态/注销/踢下线由 Redis 管理
     */
    @Bean
    public StpLogic getStpLogicJwt() {
        return new StpLogicJwtForSimple();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SaInterceptor(handler -> {
                    // 放行 CORS 预检请求
                    SaRouter.match(SaHttpMethod.OPTIONS).stop();

                    // 仅拦截本项目业务模块 Controller（放行 Swagger / OpenAPI / Spring 内置端点）
                    if (!(handler instanceof HandlerMethod handlerMethod)
                            || !handlerMethod.getBeanType().getPackageName().startsWith("com.rengar.module")) {
                        return;
                    }

                    // 1. 校验登录态
                    StpUtil.checkLogin();

                    // 2. 校验用户存在且未被禁用
                    Integer userId = StpUtil.getLoginIdAsInt();
                    User user = userMapper.selectById(userId);
                    if (user == null || user.getStatus() == StatusEnum.DISABLED) {
                        StpUtil.logout(userId);
                        throw BusinessException.unauthorized("无效的认证凭证");
                    }

                    // 3. 除 /auth/** 与 /captcha/** 外，其余业务路由均校验接口访问权（未入 apis 表默认拒绝 403）
                    SaRouter.match("/**")
                            .notMatch("/auth/**", "/captcha/**")
                            .check(r -> checkRouteApi());
                }))
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/docs",
                        "/docs/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html",
                        "/v3/api-docs/**",
                        "/error",
                        "/favicon.ico"
                );
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(currentUserArgumentResolver);
    }

    private void checkRouteApi() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            throw BusinessException.forbidden("接口未纳入接口管理，拒绝访问");
        }
        HttpServletRequest request = attributes.getRequest();
        String apiPath = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (!StringUtils.hasText(apiPath)) {
            throw BusinessException.forbidden("接口未纳入接口管理，拒绝访问");
        }
        String apiMethod = request.getMethod().toUpperCase(Locale.ROOT);

        // 超级管理员拥有所有接口访问权，直接放行
        if (StpUtil.hasRole(AppConstants.ADMIN_ROLE_CODE)) {
            return;
        }

        // 按 (method, path) 查找接口定义：未入表默认拒绝（403）
        Api apiRecord = apiMapper.selectOne(
                new LambdaQueryWrapper<Api>()
                        .eq(Api::getMethod, apiMethod)
                        .eq(Api::getPath, apiPath)
                        .last("LIMIT 1")
        );
        if (apiRecord == null) {
            throw BusinessException.forbidden("接口未纳入接口管理，拒绝访问");
        }
        if (apiRecord.getStatus() == StatusEnum.DISABLED) {
            throw BusinessException.forbidden("该接口已被禁用");
        }

        // 通过 Sa-Token StpInterfaceImpl 校验当前用户是否具备该 (method:path) 接口访问权
        StpUtil.checkPermission(apiMethod + ":" + apiPath);
    }
}
