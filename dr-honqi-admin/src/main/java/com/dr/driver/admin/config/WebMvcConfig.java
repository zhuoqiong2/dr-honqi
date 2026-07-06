package com.dr.driver.admin.config;

import com.dr.driver.admin.interceptor.AdminJwtAuthInterceptor;
import com.dr.driver.admin.interceptor.RateLimitInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC配置
 * 简化版：提取常量，优化配置
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private RateLimitInterceptor rateLimitInterceptor;

    @Autowired
    private AdminJwtAuthInterceptor adminJwtAuthInterceptor;

    // 公共排除路径常量
    private static final String[] EXCLUDE_PATTERNS = {
            "/api/auth/login",
            "/api/auth/refresh-token",
            "/driver/login",
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/swagger-resources/**",
            "/webjars/**",
            "/actuator/**",
            "/error",
            "/payment/**",
            "/callback/**"
    };

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // JWT认证拦截器
        registry.addInterceptor(adminJwtAuthInterceptor)
                .addPathPatterns("/api/**", "/driver/**")
                .excludePathPatterns(EXCLUDE_PATTERNS);

        // 限流拦截器
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/api/**", "/driver/**")
                .excludePathPatterns(EXCLUDE_PATTERNS);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("Authorization")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
