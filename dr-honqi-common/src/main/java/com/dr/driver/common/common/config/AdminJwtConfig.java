package com.dr.driver.common.common.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.validation.constraints.NotNull;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

@Slf4j
@Component
public class AdminJwtConfig {
    
    @Value("${admin.jwt.secret:}")
    private String secret;

    @Value("${admin.jwt.secret-key-id:default}")
    private String keyId;

    @Value("${admin.jwt.refresh-token-expire-time:86400000}")
    private long refreshTokenExpireTime;

    @Value("${admin.jwt.access-token-expire-time:172800000}")
    private long accessTokenExpireTime;

    @Value("${admin.jwt.algorithm:HS512}")
    private String algorithm;

    private Key signingKey;
    private SignatureAlgorithm signatureAlgorithm;

    @PostConstruct
    public void init() {
        try {
            if (secret == null || secret.trim().isEmpty()) {
                log.warn("Admin JWT密钥未配置，使用自动生成的临时密钥（生产环境请配置环境变量）");
                byte[] keyBytes = new byte[64];
                new java.security.SecureRandom().nextBytes(keyBytes);
                this.signingKey = new SecretKeySpec(keyBytes, SignatureAlgorithm.HS512.getJcaName());
                this.signatureAlgorithm = SignatureAlgorithm.HS512;
            } else {
                this.signatureAlgorithm = SignatureAlgorithm.forName(algorithm);
                byte[] keyBytes = getKeyBytes();

                this.signingKey = new SecretKeySpec(keyBytes, signatureAlgorithm.getJcaName());
                log.info("Admin JWT配置初始化成功，算法: {}, 密钥ID: {}, 密钥长度: {}字节", 
                    algorithm, keyId, keyBytes.length);
            }
        } catch (Exception e) {
            log.error("Admin JWT配置初始化失败", e);
            throw new RuntimeException("Admin JWT配置初始化失败", e);
        }
    }

    @NotNull
    private byte[] getKeyBytes() {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);

        if (signatureAlgorithm == SignatureAlgorithm.HS256) {
            if (keyBytes.length < 32) {
                throw new IllegalArgumentException("HS256算法要求密钥至少32字节");
            }
        } else if (signatureAlgorithm == SignatureAlgorithm.HS384) {
            if (keyBytes.length < 48) {
                throw new IllegalArgumentException("HS384算法要求密钥至少48字节");
            }
        } else if (signatureAlgorithm == SignatureAlgorithm.HS512) {
            if (keyBytes.length < 64) {
                throw new IllegalArgumentException("HS512算法要求密钥至少64字节");
            }
        }
        return keyBytes;
    }

    public String createToken(Long userId, String username) {
        return createToken(userId, username, accessTokenExpireTime);
    }

    public String createToken(Long userId, String username, long expireTime) {
        return createToken0(userId, username, "admin", expireTime);
    }

    public String createToken(Long userId, String username, String type, long expireTime) {
        return createToken0(userId, username, type, expireTime);
    }

    public String createRefreshToken(Long userId, String username) {
        return createToken0(userId, username, "admin", refreshTokenExpireTime);
    }

    private String createToken0(Long userId, String username, String type, long expireTime) {
        Date now = new Date();
        Date expireDate = new Date(now.getTime() + expireTime);
        
        return Jwts.builder()
                .setSubject(userId.toString())
                .claim("username", username)
                .claim("kid", keyId)
                .claim("type", type)
                .setIssuedAt(now)
                .setExpiration(expireDate)
                .signWith(signatureAlgorithm, signingKey)
                .compact();
    }

    public Claims getClaims(String token) {
        return Jwts.parser()
                .setSigningKey(signingKey)
                .parseClaimsJws(token)
                .getBody();
    }

    public Long getUserId(String token) {
        return Long.valueOf(getClaims(token).getSubject());
    }

    public boolean isExpired(String token) {
        try {
            return getClaims(token).getExpiration().before(new Date());
        } catch (Exception e) {
            return true;
        }
    }

    public String getUsername(String token) {
        return getClaims(token).get("username", String.class);
    }

    public String getKeyId() {
        return keyId;
    }

    public long getAccessTokenExpireTime() {
        return accessTokenExpireTime;
    }

    public long getRefreshTokenExpireTime() {
        return refreshTokenExpireTime;
    }
}