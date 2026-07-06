package com.dr.driver.common.common.util;

import lombok.extern.slf4j.Slf4j;
import org.mindrot.jbcrypt.BCrypt;

@Slf4j
public class PasswordGenerator {
    public static void main(String[] args) {
        String password = "admin123";
        String salt = "";
        
        String hashedPassword = BCrypt.hashpw(password + salt, BCrypt.gensalt());
        log.info("Password: {}", password);
        log.info("Salt: {}", salt);
        log.info("Hashed Password: {}", hashedPassword);
        
        boolean matches = BCrypt.checkpw(password + salt, hashedPassword);
        log.info("Matches: {}", matches);
    }
}