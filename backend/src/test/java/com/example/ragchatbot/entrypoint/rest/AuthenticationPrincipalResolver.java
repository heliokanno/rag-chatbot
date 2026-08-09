package com.example.ragchatbot.entrypoint.rest;

import com.example.ragchatbot.domain.entity.User;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * Test utility that resolves @AuthenticationPrincipal parameters in standalone MockMvc tests.
 */
class AuthenticationPrincipalResolver implements HandlerMethodArgumentResolver {

    private static User user;

    static void setUser(User user) {
        AuthenticationPrincipalResolver.user = user;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(AuthenticationPrincipal.class);
    }

    @Override
    public Object resolveArgument(MethodParameter parameter,
                                  ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest,
                                  WebDataBinderFactory binderFactory) {
        return user;
    }
}
