package com.dr.driver.admin.interceptor;

import com.dr.driver.admin.util.AdminJwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Admin JWT认证拦截器
 * 统一处理Token验证，不需要前端传入Bearer前缀
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminJwtAuthInterceptor implements HandlerInterceptor {

    private final AdminJwtUtil jwtUtil;
    @Qualifier("adminRedisTemplate")
    private final RedisTemplate<String, Object> adminRedisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 调试日志
        log.info("===== JWT拦截器收到请求 ===== URI: {}", request.getRequestURI());

        // 只处理API请求
        String uri = request.getRequestURI();
        if (!uri.startsWith("/api/") && !uri.startsWith("/driver/")) {
            return true;
        }

        // 放行OPTIONS预检请求（让CORS配置生效）
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            log.info("=== 放行(OPTIONS预检) === URI: {}", uri);
            return true;
        }

        // 放行不需要认证的路径
        if (isExcludePath(uri)) {
            log.info("=== 放行(不在/api/路径) === URI: {}", uri);
            return true;
        }

        // 提取Token（支持Bearer前缀和无前缀）
        String token = extractToken(request);
        log.info("=== Interceptor开始 === URI={} Method={}", uri, request.getMethod());
        log.info("Authorization头: {}", request.getHeader("Authorization"));
        log.info("Token: {}", token != null ? token.substring(0, Math.min(20, token.length())) + "..." : "null");
        if (token == null || token.trim().isEmpty()) {
            log.warn("=== 拦截: Token为空 === URI: {}", uri);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"Token不能为空\",\"data\":null}");
            return false;
        }

        try {
            // 1. 验证JWT token
            jwtUtil.validateToken(token);

            // 2. 验证Redis中是否存在token
            String tokenKey = "admin:token:" + token;
            log.info("Redis Key: {}", tokenKey);
            log.info("Token长度: {}", token.length());
            Object tokenData = adminRedisTemplate.opsForValue().get(tokenKey);
            log.info("Redis查询结果: exists={}", tokenData != null);

            if (tokenData == null) {
                log.warn("=== 拦截: Redis中Token不存在 === Key: {}", tokenKey);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":401,\"message\":\"Token无效或已过期\",\"data\":null}");
                return false;
            }

            // 3. 判断用户类型，外部用户只能访问external接口
            String userType = tokenData.toString();
            if ("2".equals(userType) && !uri.contains("/driver/")) {
                log.warn("=== 拦截: 外部用户不允许访问后台接口 === URI: {}", uri);
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":403,\"message\":\"无权限访问\",\"data\":null}");
                return false;
            }

            // 4. 将userId放入request属性，供后续使用
            String userId = jwtUtil.getAdminUserId(token).toString();
            request.setAttribute("currentUserId", Long.parseLong(userId));
            request.setAttribute("currentUsername", jwtUtil.getUsername(token));

            log.info("Token验证通过，用户ID: {}", userId);
            log.info("=== Interceptor放行 ===");
            return true;

        } catch (Exception e) {
            log.error("=== 拦截: Token验证失败 === URI: {} 原因: {}", uri, e.getMessage());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"Token验证失败\",\"data\":null}");
            return false;
        }
    }

    /**
     * 从请求中提取Token，支持Bearer前缀
     */
    private String extractToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && !authHeader.isEmpty()) {
            // 移除Bearer前缀
            if (authHeader.startsWith("Bearer ")) {
                return authHeader.substring(7).trim();
            }
            // 防止 "Bearer Bearer xxx" 双重前缀
            if (authHeader.startsWith("Bearer")) {
                return authHeader.substring(6).trim();
            }
            // 直接使用header值
            return authHeader.trim();
        }

        // 也支持从参数中获取（兼容）
        String paramToken = request.getParameter("token");
        if (paramToken != null && !paramToken.isEmpty()) {
            return paramToken;
        }

        return null;
    }

    /**
     * 判断是否是不需要认证的路径
     */
    private boolean isExcludePath(String uri) {
        // 登录相关
        if (uri.contains("/api/auth/login") || uri.contains("/api/auth/refresh-token")) {
            return true;
        }
        // 外部登录API
        if (uri.equals("/driver/login")) {
            return true;
        }
        // Swagger
        if (uri.contains("/swagger-ui") || uri.contains("/v3/api-docs") ||
            uri.contains("/swagger-resources") || uri.contains("/webjars")) {
            return true;
        }
        // 监控端点
        if (uri.contains("/actuator")) {
            return true;
        }
        // 错误页面
        if (uri.contains("/error")) {
            return true;
        }
        // 支付回调
        if (uri.contains("/payment/")) {
            return true;
        }

        return false;
    }
}
