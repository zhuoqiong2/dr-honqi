package com.dr.driver.app.config;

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
@Profile("!admin")
public class AppSecurityConfig extends WebSecurityConfigurerAdapter {

    @Value("${cors.allowed-origins:*}")
    private String allowedOrigins;

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http
                .cors().and()
                // 关闭CSRF
                .csrf().disable()
                // 无状态会话
                .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                .and()
                // 权限配置
                .authorizeRequests()
                // 登录相关路径不需要认证
                .antMatchers("/auth/loginByPassword", "/auth/loginBySms", "/auth/register", "/auth/sendSmsCode", "/auth/resetPassword").permitAll()
                // Swagger相关路径不需要认证
                .antMatchers("/swagger-ui/**", "/v3/api-docs/**", "/swagger-resources/**", "/webjars/**").permitAll()
                // 其他API由JWT拦截器进行认证
                .anyRequest().permitAll();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        // 从配置中读取允许的来源，支持逗号分隔的多个值
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .collect(Collectors.toList());

        // 开发/测试环境：支持localhost和特定测试域名
        if (allowedOrigins.contains("*")) {
            // 开发/测试环境：允许特定开发来源
            config.setAllowedOriginPatterns(Arrays.asList(
                    "http://localhost:*",
                    "http://127.0.0.1:*",
                    "http://192.168.*.*:*",
                    "file://*",
                    "widget://*"
            ));
            // 开发环境允许null origin（App WebView）
            config.setAllowCredentials(true);
        } else {
            // 生产环境：使用精确域名列表 + 移动端App特殊处理 + 局域网支持
            // 分离HTTP/HTTPS域名和App特殊scheme
            List<String> httpOrigins = origins.stream()
                    .filter(o -> o.startsWith("http://") || o.startsWith("https://"))
                    .collect(Collectors.toList());
            List<String> appSchemes = origins.stream()
                    .filter(o -> o.startsWith("app://") || o.startsWith("android-app://") || o.startsWith("ios-app://") || o.startsWith("file://") || o.startsWith("widget://"))
                    .collect(Collectors.toList());

            // 检查是否有192.168网段的配置
            boolean has192168 = origins.stream().anyMatch(o -> o.contains("192.168"));

            if (!httpOrigins.isEmpty()) {
                config.setAllowedOrigins(httpOrigins);
            }

            // 移动端App特殊scheme需要用allowedOriginPatterns
            List<String> patterns = new java.util.ArrayList<>();
            if (!appSchemes.isEmpty()) {
                patterns.addAll(appSchemes);
            }

            // 添加192.168局域网支持
            if (has192168) {
                patterns.add("http://192.168.*.*:*");
            }

            // uniapp/App打包后可能使用file://或widget://协议
            patterns.add("file://*");
            patterns.add("widget://*");

            if (!patterns.isEmpty()) {
                config.setAllowedOriginPatterns(patterns);
            }

            // 允许null origin（uniapp App端WebView）
            config.setAllowCredentials(true);
        }

        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        // 允许移动端常用Headers
        config.setAllowedHeaders(Arrays.asList("Content-Type", "Authorization", "X-Requested-With", "Accept", "Origin", "Access-Control-Request-Method", "Access-Control-Request-Headers", "X-App-Type", "Device-Id", "Device-Model", "OS-Version", "App-Version"));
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
