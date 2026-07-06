package com.dr.driver.admin.aspect;

import com.dr.driver.admin.util.AdminJwtUtil;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.common.common.exception.BusinessException;
import com.dr.driver.common.common.exception.TokenInvalidException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@Slf4j
@Aspect
@Component
@Profile("!admin")  // 禁用admin profile，使用Interceptor统一认证
@RequiredArgsConstructor
public class RequirePermissionAspect {

    private final AdminJwtUtil jwtUtil;
    @Qualifier("adminRedisTemplate")
    private final RedisTemplate<String, Object> adminRedisTemplate;

    @Around("@annotation(requirePermission)")
    public Object checkPermission(ProceedingJoinPoint joinPoint, RequirePermission requirePermission) throws Throwable {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();

        String token = null;

        String authHeader = request.getHeader("Authorization");
        log.info("Authorization头: {}", authHeader);

        if (authHeader != null) {
            if (authHeader.startsWith("Bearer ")) {
                token = authHeader.substring(7).trim();
                // 防止客户端传递了 "Bearer Bearer xxx" 的情况
                if (token.startsWith("Bearer ")) {
                    token = token.substring(7).trim();
                }
                log.info("提取出的Token: {}", token);
            } else {
                token = authHeader.trim();
                log.info("提取出的Token(无Bearer): {}", token);
            }
        }

        if (token == null || token.trim().isEmpty()) {
            log.error("Token为空或无效");
            throw new BusinessException(ResultCodeEnum.TOKEN_MISSING);
        }

        try {
            log.info("开始验证Token");

            // 1. 验证JWT token
            jwtUtil.validateToken(token);
            log.info("JWT Token验证成功");

            // 2. 验证Redis中是否存在token并检查数据有效性
            String tokenKey = "admin:token:" + token;
            Object tokenData = adminRedisTemplate.opsForValue().get(tokenKey);
            log.info("Redis中Token是否存在: {}", tokenData != null);

            if (tokenData == null) {
                log.warn("Redis中不存在Token: {}", token);
                throw new BusinessException(ResultCodeEnum.TOKEN_INVALID_OR_EXPIRED);
            }

            if (!(tokenData instanceof String)) {
                log.error("Redis中Token数据类型错误: {}", tokenData.getClass());
                adminRedisTemplate.delete(tokenKey);
                throw new BusinessException(ResultCodeEnum.TOKEN_INVALID_OR_EXPIRED);
            }

            String tokenValue = (String) tokenData;
            // 清理空字符
            tokenValue = tokenValue.replaceAll("\\x00", "").trim();
            log.info("清理后的Token值: {}", tokenValue);
            if (tokenValue == null || tokenValue.isEmpty()) {
                log.error("Redis中Token值为空");
                adminRedisTemplate.delete(tokenKey);
                throw new BusinessException(ResultCodeEnum.TOKEN_INVALID_OR_EXPIRED);
            }

            log.info("Token验证通过，开始权限验证");

            // 从JWT中获取用户ID
            Long userId = jwtUtil.getAdminUserId(token);
            log.debug("RequirePermissionAspect - 从Token中获取用户ID: {}", userId);

            // 从Redis获取权限列表
            String permissionKey = "admin:permissions:" + userId;
            Object redisValue = adminRedisTemplate.opsForValue().get(permissionKey);

            // 如果Redis中没有权限数据，允许访问接口
            if (redisValue == null) {
                log.warn("RequirePermissionAspect - Redis中无权限数据，允许访问接口");
                return joinPoint.proceed();
            }

            if (!(redisValue instanceof String)) {
                log.warn("RequirePermissionAspect - Redis权限数据类型错误: {}, 允许访问接口", redisValue.getClass());
                adminRedisTemplate.delete(permissionKey);
                return joinPoint.proceed();
            }

            String redisString = (String) redisValue;
            if (redisString == null || redisString.isEmpty() || redisString.trim().isEmpty()) {
                log.warn("RequirePermissionAspect - Redis权限数据为空，允许访问接口");
                adminRedisTemplate.delete(permissionKey);
                return joinPoint.proceed();
            }

            // 清理Redis字符串中的空字符（\u0000）
            redisString = redisString.replaceAll("\\u0000", "");
            if (redisString.isEmpty() || redisString.trim().isEmpty()) {
                log.warn("RequirePermissionAspect - 清理后Redis权限数据为空，允许访问接口");
                adminRedisTemplate.delete(permissionKey);
                return joinPoint.proceed();
            }

            // 解析权限JSON
            List<String> permissions;
            try {
                ObjectMapper objectMapper = new ObjectMapper();
                permissions = objectMapper.readValue(redisString, new TypeReference<List<String>>() {});
            } catch (Exception e) {
                log.warn("RequirePermissionAspect - 解析权限JSON失败: {}, 允许访问接口", e.getMessage());
                adminRedisTemplate.delete(permissionKey);
                return joinPoint.proceed();
            }

            // 如果权限列表为空，允许访问接口
            if (permissions == null || permissions.isEmpty()) {
                log.warn("RequirePermissionAspect - 权限列表为空，允许访问接口");
                return joinPoint.proceed();
            }

            // 检查是否有权限
            if (!permissions.contains(requirePermission.value())) {
                log.error("RequirePermissionAspect - 权限不足，需要: {}, 拥有: {}", requirePermission.value(), permissions);
                throw new BusinessException(ResultCodeEnum.PERMISSION_DENIED);
            }

            log.debug("RequirePermissionAspect - 权限验证通过: {}", requirePermission.value());
            return joinPoint.proceed();

        } catch (TokenInvalidException e) {
            log.error("Token验证失败 (TokenInvalidException): {}", e.getMessage());
            throw new BusinessException(ResultCodeEnum.TOKEN_INVALID_OR_EXPIRED);
        } catch (BusinessException e) {
            log.error("Token验证失败 (BusinessException): {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Token验证失败 (Exception): {}", e.getMessage(), e);
            throw new BusinessException(ResultCodeEnum.TOKEN_INVALID_OR_EXPIRED);
        }
    }
}
