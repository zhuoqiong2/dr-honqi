package com.dr.honqi.admin;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication(scanBasePackages = {"com.dr.honqi.admin", "com.dr.honqi.common", "com.dr.honqi.service"})
@MapperScan("com.dr.honqi.service.mapper")
public class DrDriverAdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(DrDriverAdminApplication.class, args);
    }
}
