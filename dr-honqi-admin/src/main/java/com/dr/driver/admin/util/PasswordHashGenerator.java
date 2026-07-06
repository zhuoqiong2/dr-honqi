package com.dr.driver.admin.util;

import com.dr.driver.common.common.util.PasswordEncoderUtil;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class PasswordHashGenerator {
    public static void main(String[] args) {
        String password = "admin123";
        
        // 使用PasswordEncoderUtil.encode方法生成密码
        String hashedPassword = PasswordEncoderUtil.encode(password);
        log.info("Password: {}", password);
        log.info("Hashed Password: {}", hashedPassword);
        
        // 验证密码
        boolean matches = PasswordEncoderUtil.matchesDirect(password, hashedPassword);
        log.info("Matches: {}", matches);
        
        // 也测试一下带空字符串salt的情况
        String hashedPasswordWithSalt = PasswordEncoderUtil.encode(password, "");
        log.info("Hashed Password with empty salt: {}", hashedPasswordWithSalt);
        boolean matchesWithSalt = PasswordEncoderUtil.matches(password, "", hashedPasswordWithSalt);
        log.info("Matches with empty salt: {}", matchesWithSalt);
    }
}