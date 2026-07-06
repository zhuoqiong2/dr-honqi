package com.dr.honqi.app.config;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * Swagger配置类(SpringDoc OpenAPI)
 *
 * @author 系统开发组
 */
@Configuration
@Profile({"dev", "test"})
public class SwaggerConfig {

    /**
     * 配置API文档基本信息
     */
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                // 添加安全认证
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new io.swagger.v3.oas.models.Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                // API文档基本信息
                .info(new Info()
                        .title("龙昇红旗大使App端 API")
                        .description("龙昇红旗大使App端接口文档，包含用户认证、订单管理、钱包管理、车辆管理等功能。\n" +
                                "**API版本**: v1\n" +
                                "**认证方式**: JWT Token\n" +
                                "**使用说明**:\n" +
                                "1. 首先调用登录接口获取token\n" +
                                "2. 在Swagger界面右上角点击'Authorize'，输入Bearer {token}\n" +
                                "3. 然后即可调用其他需要认证的接口")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("系统开发组")
                                .email("dev@longsheng.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0.html")));
    }
}
