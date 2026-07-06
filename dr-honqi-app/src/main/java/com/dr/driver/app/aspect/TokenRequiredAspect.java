package com.dr.driver.app.aspect;

import com.dr.driver.app.util.AppJwtUtil;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.common.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

@Slf4j
@Aspect
@Component
@Profile("!admin")
@RequiredArgsConstructor
public class TokenRequiredAspect {

    private final AppJwtUtil jwtUtil;

    private final RedisTemplate<String, Object> redisTemplate;

    @Around("@annotation(tokenRequired)")
    public Object validateToken(ProceedingJoinPoint joinPoint, TokenRequired tokenRequired) throws Throwable {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();

        String token = null;

        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        }

        if (token == null || token.trim().isEmpty()) {
            throw new BusinessException(ResultCodeEnum.TOKEN_MISSING);
        }

        try {
            jwtUtil.validateToken(token);

            String tokenKey = "token:" + token;
            Boolean tokenExists = redisTemplate.hasKey(tokenKey);

            if (tokenExists == null || !tokenExists) {
                throw new BusinessException(ResultCodeEnum.TOKEN_INVALID_OR_EXPIRED);
            }

            return joinPoint.proceed();
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("Token验证失败: {}", e.getMessage());
            throw new BusinessException(ResultCodeEnum.TOKEN_INVALID_OR_EXPIRED);
        }
    }
}