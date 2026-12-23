package com.rengar.security;

import cn.dev33.satoken.stp.StpUtil;
import com.rengar.common.constant.AppConstants;
import com.rengar.module.user.entity.User;
import com.rengar.module.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * 基于 Sa-Token 解析 Controller 方法中标注 @CurrentUser 的 UserInfo 参数
 */
@Component
@RequiredArgsConstructor
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

    private final UserMapper userMapper;

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentUser.class)
                && UserInfo.class.isAssignableFrom(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory
    ) {
        Integer userId = StpUtil.getLoginIdAsInt();
        Object extraUsername = StpUtil.getExtra(AppConstants.EXTRA_USERNAME);
        String username;
        if (extraUsername != null) {
            username = extraUsername.toString();
        } else {
            User user = userMapper.selectById(userId);
            username = user != null ? user.getUsername() : "";
        }
        return new UserInfo(userId, username, StpUtil.getTokenValue());
    }
}
