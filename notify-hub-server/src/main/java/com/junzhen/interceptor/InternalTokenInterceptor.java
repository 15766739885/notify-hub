package com.junzhen.interceptor;

import com.junzhen.service.TokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class InternalTokenInterceptor implements HandlerInterceptor {
    private static final String TOKEN_HEADER = "X-Internal-Token";


    private final TokenService tokenService;

    /**
     * 校验token的拦截器, 并判断改token属于哪个业务系统
     * @param request current HTTP request
     * @param response current HTTP response
     * @param handler chosen handler to execute, for type and/or instance evaluation
     * @return
     * @throws Exception
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String token = request.getHeader(TOKEN_HEADER);
        String bizSystem = tokenService.getBizSystemByToken(token);
        request.setAttribute("bizSystem", bizSystem);
        return true;
    }
}
