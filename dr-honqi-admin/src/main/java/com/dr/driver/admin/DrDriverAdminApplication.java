package com.dr.driver.admin;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication(scanBasePackages = {"com.dr.driver.admin", "com.dr.driver.common", "com.dr.driver.service"})
@MapperScan("com.dr.driver.service.mapper")
public class DrDriverAdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(DrDriverAdminApplication.class, args);
    }
}
