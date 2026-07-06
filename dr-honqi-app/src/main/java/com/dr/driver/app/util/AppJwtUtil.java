package com.dr.driver.app.util;

import com.dr.driver.common.common.config.AppJwtConfig;
import com.dr.driver.common.common.exception.TokenInvalidException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Profile("!admin")
@RequiredArgsConstructor
public class AppJwtUtil {

    private final AppJwtConfig jwtConfig;

    public void validateToken(String token) {
        try {
            if (jwtConfig.isExpired(token)) {
                throw new TokenInvalidException();
            }
        } catch (TokenInvalidException e) {
            throw e;
        } catch (Exception e) {
            log.error("App Token验证失败: {}", e.getMessage());
            throw new TokenInvalidException();
        }
    }

    public Long getAppUserId(String token) {
        try {
            return jwtConfig.getUserId(token);
        } catch (Exception e) {
            log.error("获取App用户ID失败: {}", e.getMessage());
            throw new TokenInvalidException();
        }
    }

    public String getUsername(String token) {
        try {
            return jwtConfig.getUsername(token);
        } catch (Exception e) {
            log.error("获取App用户名失败: {}", e.getMessage());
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