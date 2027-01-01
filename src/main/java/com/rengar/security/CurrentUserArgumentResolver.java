package com.rengar.security;

import com.rengar.common.exception.BusinessException;
import com.rengar.common.response.ResponseUtil;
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
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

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
        Object current = webRequest.getAttribute(UserInfo.class.getName(), NativeWebRequest.SCOPE_REQUEST);
        if (current instanceof UserInfo user) {
            return user;
        }
        throw BusinessException.unauthorized(ResponseUtil.UNAUTH_MESSAGE);
    }
}
