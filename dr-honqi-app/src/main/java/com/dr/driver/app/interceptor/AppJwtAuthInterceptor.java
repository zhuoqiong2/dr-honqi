package com.dr.driver.app.interceptor;

import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.enums.AccountStatusEnum;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.common.common.exception.BusinessException;
import com.dr.driver.app.util.AppJwtUtil;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.service.DriverUserService;
import org.springframework.data.redis.core.RedisTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.validation.constraints.NotNull;


@Slf4j
@Component
@RequiredArgsConstructor
public class AppJwtAuthInterceptor implements HandlerInterceptor {


    private final AppJwtUtil jwtUtil;


    private final DriverUserService driverLoginService;

    private final RedisTemplate<String, Object> redisTemplate;


    @Override
    public boolean preHandle(HttpServletRequest request, @NotNull HttpServletResponse response, @NotNull Object handler) {
        String requestURI = request.getRequestURI();
        log.info("JWT拦截器执行，请求路径: {}", requestURI);
        
        // 详细日志：检查路径是否包含/auth/或/face/
        boolean containsAuth = requestURI.contains("/auth/");
        boolean containsFace = requestURI.contains("/face/");
        boolean containsFaceLogin = requestURI.contains("/face/login/");
        log.info("路径分析 - containsAuth: {}, containsFace: {}, containsFaceLogin: {}", 
                containsAuth, containsFace, containsFaceLogin);
        
        // 检查是否为Swagger相关路径或其他公共路径，如果是则直接放行
        // 注意：/auth/路径中，/auth/login和/auth/register是公开的，其他需要登录
        boolean isPublicAuthPath = requestURI.contains("/auth/login") || requestURI.contains("/auth/register")
                           || requestURI.contains("/auth/sms") || requestURI.contains("/auth/reset");
        if (requestURI.contains("/swagger-ui") || requestURI.contains("/v3/api-docs") ||
            requestURI.contains("/swagger-resources") || requestURI.contains("/webjars") ||
            requestURI.contains("/actuator") || requestURI.contains("/error") ||
            isPublicAuthPath ||
            containsFaceLogin) {
            log.info("Swagger或公共路径，放行请求: {}", requestURI);
            return true;
        }
        
        // 确保人脸识别路径经过JWT验证
        if (containsFace) {
            log.info("人脸识别路径，需要JWT验证: {}", requestURI);
        }
        
        // 获取token（从请求头Authorization中获取，格式：Bearer token）
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("未找到有效的Authorization头: {}", authHeader);
            jwtUtil.validateToken(null); // 触发token无效异常
        }

        assert authHeader != null;
        String token = authHeader.substring(7);
        jwtUtil.validateToken(token); // 验证token有效性

        // 从token中获取用户ID和用户名
        Long userId = jwtUtil.getAppUserId(token);
        String username = jwtUtil.getUsername(token);
        
        log.info("从token中解析用户信息 - userId: {}, username: {}", userId, username);
        
        // 验证token是否为最新的（实现单点登录）
        String redisKey = String.format("app:user:token:%d", userId);
        Object storedToken = redisTemplate.opsForValue().get(redisKey);
        
        // 处理Redis序列化问题：存储的token可能被JSON序列化器包裹了多层引号
        String storedTokenStr = null;
        if (storedToken != null) {
            storedTokenStr = storedToken.toString();
            // 如果存储的token被引号包裹，去除所有引号
            while (storedTokenStr.startsWith("\"") && storedTokenStr.endsWith("\"")) {
                storedTokenStr = storedTokenStr.substring(1, storedTokenStr.length() - 1);
            }
        }
        
        if (storedToken == null || !token.equals(storedTokenStr)) {
            log.warn("Token已失效（可能已在其他设备登录）- userId: {}, 当前token: {}, 存储的token: {}, 处理后: {}",
                    userId, token, storedToken, storedTokenStr);
            throw new BusinessException(ResultCodeEnum.TOKEN_REPLACED);
        }
        
        // 将用户ID和用户名存入请求属性，供后续使用
        request.setAttribute("userId", userId);
        request.setAttribute("username", username);

        // 2. 校验用户状态（web模块依赖service，可直接查询实体）
        DriverUser user = driverLoginService.getById(userId);
        if (user == null) {
            log.error("用户不存在，userId: {}", userId);
            throw new BusinessException(ResultCodeEnum.USER_NOT_FOUND);
        }
        if (user.getAccountStatus() != AccountStatusEnum.NORMAL.getCode()) {
            log.error("用户账号非正常状态，userId: {}, accountStatus: {}", userId, user.getAccountStatus());
            throw new BusinessException(ResultCodeEnum.ACCOUNT_FORBIDDEN);
        }

        // 3. 将userId和username存入common模块的上下文
        AppUserContext.setUserId(userId);
        AppUserContext.setUsername(username);
        
        log.info("用户信息已存入AppUserContext - userId: {}, username: {}", 
                AppUserContext.getCurrentUserId(), AppUserContext.getCurrentUsername());
        
        // 4. 存储更多用户信息到上下文
        AppUserContext.setUserInfo("userId", userId);
        AppUserContext.setUserInfo("username", username);
        AppUserContext.setUserInfo("accountStatus", user.getAccountStatus());
        return true;
    }

    /**
     * 请求完成后清除用户上下文（必须完整声明参数）
     */
    @Override
    public void afterCompletion(@NotNull HttpServletRequest request,
                                @NotNull HttpServletResponse response,
                                @NotNull Object handler,
                                Exception ex) {
        log.info("清除用户上下文");
        // 清除ThreadLocal中的用户信息，避免内存泄漏
        AppUserContext.clear();
    }

}