package com.dr.driver.admin.interceptor;

import com.dr.driver.common.common.annotation.AppRateLimit;
import com.dr.driver.common.common.util.RateLimiterUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.validation.constraints.NotNull;

@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    private final RateLimiterUtil rateLimiterUtil;

    @Override
    public boolean preHandle(@NotNull HttpServletRequest request, @NotNull HttpServletResponse response, @NotNull Object handler) {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        HandlerMethod handlerMethod = (HandlerMethod) handler;
        AppRateLimit rateLimit = handlerMethod.getMethodAnnotation(AppRateLimit.class);
        if (rateLimit == null) {
            return true;
        }

        String type = rateLimit.type();
        int maxCount = rateLimit.maxCount();
        int period = rateLimit.period();

        try {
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
        } catch (Exception e) {
            // 异常会被GlobalExceptionHandler处理
            throw e;
        }

        return true;
    }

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
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
