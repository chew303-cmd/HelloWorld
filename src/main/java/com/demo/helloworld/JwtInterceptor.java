package com.demo.helloworld;

import org.springframework.web.servlet.HandlerInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class JwtInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 放行登录接口
        if (request.getRequestURI().contains("/login")) {
            return true;
        }

        String token = request.getHeader("Authorization");
        if (token == null || token.isEmpty()) {
            response.setStatus(401);
            response.getWriter().write("请先登录");
            return false;
        }

        try {
            String username = JwtUtil.validateToken(token);
            System.out.println("当前用户: " + username);
            return true;
        } catch (Exception e) {
            response.setStatus(401);
            response.getWriter().write("token 无效或已过期");
            return false;
        }
    }
}
