package com.dr.driver.admin.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Configuration
@EnableWebSecurity
@Profile("admin")
public class AdminSecurityConfig extends WebSecurityConfigurerAdapter {

    @Value("${cors.allowed-origins:*}")
    private String allowedOrigins;

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http
                .cors().and()
                .csrf().disable()
                .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                .and()
                .authorizeRequests()
                // 优先放行登录和认证相关接口
                .antMatchers("/api/auth/login").permitAll()
                .antMatchers("/api/auth/refresh-token").permitAll()
                .antMatchers("/api/driver/login").permitAll()
                // 放行Swagger文档
                .antMatchers("/swagger-ui.html").permitAll()
                .antMatchers("/swagger-ui/**").permitAll()
                .antMatchers("/v3/api-docs/**").permitAll()
                .antMatchers("/swagger-resources/**").permitAll()
                .antMatchers("/webjars/**").permitAll()
                // 放行监控端点
                .antMatchers("/actuator/**").permitAll()
                .antMatchers("/error").permitAll()
                // 放行支付回调
                .antMatchers("/payment/**").permitAll()
                // 其他API由JWT拦截器进行认证
                .anyRequest().permitAll();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        // 从配置中读取允许的来源，支持逗号分隔的多个值
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(o -> !o.isEmpty())
                .collect(Collectors.toList());

        if (allowedOrigins.contains("*")) {
            // 通配符模式：允许所有来源（包括HTTP和HTTPS）
            config.addAllowedOriginPattern("*");
        } else {
            // 精确配置：从 origins 列表提取域名，同时支持http和https
            List<String> patterns = new java.util.ArrayList<>();
            for (String origin : origins) {
                String cleanOrigin = origin.replace("http://", "").replace("https://", "");
                String host;
                if (cleanOrigin.contains(":")) {
                    String[] parts = cleanOrigin.split(":");
                    host = parts[0];
                } else {
                    host = cleanOrigin;
                }
                // 同时支持http和https
                patterns.add("http://" + host + ":*");
                patterns.add("https://" + host + ":*");
            }
            // 添加本地网络支持
            patterns.add("http://192.168.*.*:*");
            config.setAllowedOriginPatterns(patterns);
        }
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        // 允许常用Headers
        config.setAllowedHeaders(Arrays.asList("Content-Type", "Authorization", "X-Requested-With", "Accept", "Origin", "Access-Control-Request-Method", "Access-Control-Request-Headers"));
        config.setExposedHeaders(Arrays.asList("Authorization", "Content-Disposition"));
        // 允许携带凭证
        config.setAllowCredentials(true);
        // 预检请求缓存时间（秒）
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
