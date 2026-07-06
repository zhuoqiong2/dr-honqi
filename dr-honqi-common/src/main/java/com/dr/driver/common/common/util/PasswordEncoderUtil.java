package com.dr.driver.common.common.util;

import org.mindrot.jbcrypt.BCrypt;

import java.util.UUID;

public class PasswordEncoderUtil {

    public static String generateSalt() {
        return UUID.randomUUID().toString().replaceAll("-", "").substring(0, 16);
    }

    public static String encode(String password, String salt) {
        return BCrypt.hashpw(password + salt, BCrypt.gensalt());
    }

    public static String encode(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt());
    }

    public static boolean matches(String rawPassword, String salt, String encodedPassword) {
        return BCrypt.checkpw(rawPassword + salt, encodedPassword);
    }

    public static boolean matches(String rawPassword, String encodedPassword) {
        if (encodedPassword == null || encodedPassword.isEmpty()) {
            return false;
        }
        // 检查是否是有效的BCrypt哈希格式
        if (!encodedPassword.startsWith("$2a$") && !encodedPassword.startsWith("$2b$") && !encodedPassword.startsWith("$2y$")) {
            return false;
        }
        // 2y 是 PHP 使用的前缀，转换为 2a 进行验证
        String normalizedHash = encodedPassword.startsWith("$2y$") ? "$2a$" + encodedPassword.substring(4) : encodedPassword;
        try {
            return BCrypt.checkpw(rawPassword, normalizedHash);
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean matchesDirect(String rawPassword, String encodedPassword) {
        if (encodedPassword == null || encodedPassword.isEmpty()) {
            return false;
        }
        // 检查是否是有效的BCrypt哈希格式
        if (!encodedPassword.startsWith("$2a$") && !encodedPassword.startsWith("$2b$") && !encodedPassword.startsWith("$2y$")) {
            return false;
        }
        // 2y 是 PHP 使用的前缀，转换为 2a 进行验证
        String normalizedHash = encodedPassword.startsWith("$2y$") ? "$2a$" + encodedPassword.substring(4) : encodedPassword;
        try {
            return BCrypt.checkpw(rawPassword, normalizedHash);
        } catch (Exception e) {
            return false;
        }
    }
}