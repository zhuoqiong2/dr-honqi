package com.dr.driver.admin.aspect;

import com.dr.driver.admin.util.AdminJwtUtil;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.common.common.exception.BusinessException;
import com.dr.driver.common.common.exception.TokenInvalidException;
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

@Slf4j
@Aspect
@Component
@Profile("!admin")  // 禁用admin profile，使用Interceptor统一认证
@RequiredArgsConstructor
public class AdminTokenRequiredAspect {

    private final AdminJwtUtil jwtUtil;
    @Qualifier("adminRedisTemplate")
    private final RedisTemplate<String, Object> adminRedisTemplate;

    @Around("@annotation(tokenRequired)")
    public Object validateToken(ProceedingJoinPoint joinPoint, TokenRequired tokenRequired) throws Throwable {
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

            log.info("Token验证通过，允许访问接口");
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
