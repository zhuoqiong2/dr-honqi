package com.dr.driver.app;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication(scanBasePackages = {"com.dr.driver.app", "com.dr.driver.common", "com.dr.driver.service"})
@MapperScan("com.dr.driver.service.mapper")
public class DrDriverAppApplication {

    public static void main(String[] args) {
        SpringApplication.run(DrDriverAppApplication.class, args);
    }
}
