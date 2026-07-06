package com.dr.driver.app.interceptor;

import com.dr.driver.common.common.annotation.AppRateLimit;
import com.dr.driver.common.common.util.RateLimiterUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.validation.constraints.NotNull;

/**
 * 限流拦截器（拦截带有 @RateLimit 注解的接口）
 */
@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    private final RateLimiterUtil rateLimiterUtil;

    @Override
    public boolean preHandle(@NotNull HttpServletRequest request, @NotNull HttpServletResponse response, @NotNull Object handler) {
        // 1. 判断是否为控制器方法
        if (!(handler instanceof HandlerMethod)) {
            return true; // 非控制器方法，直接放行
        }

        // 2. 获取方法上的 @RateLimit 注解
        HandlerMethod handlerMethod = (HandlerMethod) handler;
        AppRateLimit rateLimit = handlerMethod.getMethodAnnotation(AppRateLimit.class);
        if (rateLimit == null) {
            return true; // 无注解，直接放行
        }

        // 3. 根据限流类型执行限流检查
        String type = rateLimit.type();
        int maxCount = rateLimit.maxCount();
        int period = rateLimit.period();

        switch (type) {
            case "ip":
                String ip = getClientIp(request);
                rateLimiterUtil.checkByIp(ip, maxCount, period);
                break;
            case "user":
                Long userId = (Long) request.getAttribute("currentUserId");
                if (userId == null) {
                    break;
                }
                rateLimiterUtil.checkByUserId(userId, maxCount, period);
                break;
            case "api":
                String apiPath = request.getRequestURI();
                rateLimiterUtil.checkByApi(apiPath, maxCount, period);
                break;
            default:
                throw new IllegalArgumentException("不支持的限流类型：" + type);
        }

        return true; // 限流检查通过，放行
    }

    /**
     * 获取客户端真实IP（兼容代理场景）
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 多级代理时，取第一个IP
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
