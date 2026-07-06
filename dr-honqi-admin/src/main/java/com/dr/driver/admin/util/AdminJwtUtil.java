package com.dr.driver.admin.util;

import com.dr.driver.common.common.config.AdminJwtConfig;
import com.dr.driver.common.common.exception.TokenInvalidException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@Profile("admin")
public class AdminJwtUtil {

    private final AdminJwtConfig jwtConfig;

    public void validateToken(String token) {
        try {
            if (jwtConfig.isExpired(token)) {
                throw new TokenInvalidException();
            }
        } catch (TokenInvalidException e) {
            throw e;
        } catch (Exception e) {
            log.error("Admin Token验证失败: {}", e.getMessage());
            throw new TokenInvalidException();
        }
    }

    public Long getAdminUserId(String token) {
        try {
            return jwtConfig.getUserId(token);
        } catch (Exception e) {
            log.error("获取Admin用户ID失败: {}", e.getMessage());
            throw new TokenInvalidException();
        }
    }

    public String getUsername(String token) {
        try {
            return jwtConfig.getUsername(token);
        } catch (Exception e) {
            log.error("获取Admin用户名失败: {}", e.getMessage());
            throw new TokenInvalidException();
        }
    }

    public String createToken(Long userId, String username) {
        return jwtConfig.createToken(userId, username);
    }

    public String createRefreshToken(Long userId, String username) {
        return jwtConfig.createRefreshToken(userId, username);
    }
}