package com.dr.driver.app.config;

import com.dr.driver.app.interceptor.AppJwtAuthInterceptor;
import com.dr.driver.app.interceptor.RateLimitInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC配置
 * 简化版：移除重复路径，提取常量，优化配置
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private RateLimitInterceptor rateLimitInterceptor;

    @Autowired
    private AppJwtAuthInterceptor appJwtAuthInterceptor;

    // 公共排除路径常量
    private static final String[] COMMON_EXCLUDE_PATTERNS = {
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/v3/api-docs/**",
            "/swagger-resources/**",
            "/webjars/**",
            "/actuator/**",
            "/error",
            "/wgt/**"
    };

    // 认证相关排除路径
    private static final String[] AUTH_EXCLUDE_PATTERNS = {
            "/auth/loginByPassword",
            "/auth/loginBySms",
            "/auth/register",
            "/auth/sendSmsCode",
            "/auth/resetPassword",
            "/auth/logout",
            "/auth/refreshToken"
    };

    /**
     * 配置静态资源映射 - wgt更新包
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 映射 /wgt/ 路径到服务器上的 /opt/dragonrise/web 目录
        registry.addResourceHandler("/wgt/**")
                .addResourceLocations("file:/opt/dragonrise/web/");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 注册JWT认证拦截器
        // 注意：拦截器路径匹配是基于 context-path 之后的路径
        // 因为配置了 server.servlet.context-path=/app，所以这里使用 /**
        registry.addInterceptor(appJwtAuthInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(COMMON_EXCLUDE_PATTERNS)
                .excludePathPatterns(AUTH_EXCLUDE_PATTERNS);
        
        // 注册限流拦截器
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(COMMON_EXCLUDE_PATTERNS);
    }

    /**
     * 全局跨域配置
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // 注意：CORS配置的路径匹配是基于 context-path 之后的路径
        // 因为配置了 server.servlet.context-path=/app，所以这里使用 /**
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("Authorization")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
