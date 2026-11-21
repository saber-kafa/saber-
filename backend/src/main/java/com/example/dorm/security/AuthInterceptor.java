package com.example.dorm.security;

import com.example.dorm.common.BizException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

/**
 * JWT 鉴权拦截器：校验 Authorization 头 + 角色注解
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    @Value("${app.jwt.header:Authorization}")
    private String header;

    @Value("${app.jwt.prefix:Bearer }")
    private String prefix;

    public AuthInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String token = request.getHeader(header);
        if (token == null || token.isBlank()) {
            throw BizException.unauthorized("未登录或登录已过期，请重新登录");
        }
        if (prefix != null && !prefix.isBlank() && token.startsWith(prefix)) {
            token = token.substring(prefix.length());
        }

        LoginUser user;
        try {
            user = jwtUtil.parse(token.trim());
        } catch (Exception e) {
            throw BizException.unauthorized("登录凭证无效或已过期，请重新登录");
        }
        UserContext.set(user);

        if (handler instanceof HandlerMethod handlerMethod) {
            RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
            if (requireRole == null) {
                requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
            }
            if (requireRole != null && requireRole.value().length > 0) {
                boolean allowed = Arrays.asList(requireRole.value()).contains(user.getRole());
                if (!allowed) {
                    throw BizException.forbidden("当前账号无权限执行该操作（需要 "
                            + String.join("/", requireRole.value()) + " 角色）");
                }
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }
}
