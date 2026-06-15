package com.seckill.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.seckill.context.UserContext;
import com.seckill.dto.Result;
import com.seckill.util.JwtUtil;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class LoginInterceptor implements HandlerInterceptor {

    @Resource
    private JwtUtil jwtUtil;

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {
        // ① 从请求头取 Authorization
        String authHeader = request.getHeader("Authorization");

        // ② 检查格式：必须是 "Bearer xxx"
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.setContentType("application/json;charset=UTF-8");
            response.setStatus(401);
            response.getWriter().write(
                    objectMapper.writeValueAsString(
                            Result.fail(401, "未登录或token已过期")
                    )
            );
            return false;  // false = 拦截，不放行
        }

        // ③ 掐掉 "Bearer " 前缀，取纯 token
        String token = authHeader.substring(7);

        // ④ 校验 token
        try {
            if (jwtUtil.isTokenExpired(token)) {
                response.setContentType("application/json;charset=UTF-8");
                response.setStatus(401);
                response.getWriter().write(
                        objectMapper.writeValueAsString(
                                Result.fail(401, "token已过期")
                        )
                );
                return false;
            }
            Long userId = jwtUtil.getUserIdFromToken(token);
            UserContext.setUserId(userId);  // 存入 ThreadLocal
            return true;  // true = 放行

        } catch (Exception e) {
            response.setContentType("application/json;charset=UTF-8");
            response.setStatus(401);
            response.getWriter().write(
                    objectMapper.writeValueAsString(
                            Result.fail(401, "token无效")
                    )
            );
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request,
                                HttpServletResponse response,
                                Object handler,
                                Exception ex) {
        UserContext.clear();  // 请求结束，清理 ThreadLocal
    }
}
