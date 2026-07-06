package com.dr.driver.common.common.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

@Slf4j
@Component
public class AppJwtConfig {
    
    @Value("${app.jwt.secret:}")
    private String secret;

    @Value("${app.jwt.secret-key-id:default}")
    private String keyId;

    @Value("${app.jwt.refresh-token-expire-time:86400000}")
    private long refreshTokenExpireTime;

    @Value("${app.jwt.access-token-expire-time:172800000}")
    private long accessTokenExpireTime;

    @Value("${app.jwt.algorithm:HS512}")
    private String algorithm;

    private Key signingKey;
    private SignatureAlgorithm signatureAlgorithm;

    @PostConstruct
    public void init() {
        try {
            if (secret == null || secret.trim().isEmpty()) {
                // 优先从环境变量获取密钥，支持APP_JWT_SECRET和JWT_SECRET
                String envSecret = System.getenv("APP_JWT_SECRET");
                if (envSecret == null || envSecret.trim().isEmpty()) {
                    envSecret = System.getenv("JWT_SECRET");
                }
                if (envSecret != null && !envSecret.trim().isEmpty()) {
                    log.info("从环境变量获取App JWT密钥");
                    secret = envSecret.trim();
                    this.signatureAlgorithm = SignatureAlgorithm.forName(algorithm);
                    byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
                    this.signingKey = new SecretKeySpec(keyBytes, signatureAlgorithm.getJcaName());
                    log.info("App JWT配置初始化成功，算法: {}, 密钥ID: {}, 密钥长度: {}字节", 
                        algorithm, keyId, keyBytes.length);
                } else {
                    // 使用固定的默认密钥，确保token在应用重启后仍然有效
                    log.warn("App JWT密钥未配置，使用固定默认密钥（生产环境请配置环境变量）");
                    String defaultSecret = "Dragonrise6829DRAGONRISE6829drag6829DRAGONRISE6829Dragonrise6829DRAGONRISE6829";
                    secret = defaultSecret;
                    this.signatureAlgorithm = SignatureAlgorithm.HS512;
                    byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
                    this.signingKey = new SecretKeySpec(keyBytes, SignatureAlgorithm.HS512.getJcaName());
                    log.info("使用默认App JWT密钥，长度: {}字节", keyBytes.length);
                }
            } else {
                this.signatureAlgorithm = SignatureAlgorithm.forName(algorithm);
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
                
                this.signingKey = new SecretKeySpec(keyBytes, signatureAlgorithm.getJcaName());
                log.info("App JWT配置初始化成功，算法: {}, 密钥ID: {}, 密钥长度: {}字节", 
                    algorithm, keyId, keyBytes.length);
            }
        } catch (Exception e) {
            log.error("App JWT配置初始化失败", e);
            throw new RuntimeException("App JWT配置初始化失败", e);
        }
    }

    public String createToken(Long userId, String username) {
        return createToken(userId, username, accessTokenExpireTime);
    }

    public String createRefreshToken(Long userId, String username) {
        return createToken(userId, username, refreshTokenExpireTime);
    }

    private String createToken(Long userId, String username, long expireTime) {
        Date now = new Date();
        Date expireDate = new Date(now.getTime() + expireTime);
        
        return Jwts.builder()
                .setSubject(userId.toString())
                .claim("username", username)
                .claim("kid", keyId)
                .claim("type", "app")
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