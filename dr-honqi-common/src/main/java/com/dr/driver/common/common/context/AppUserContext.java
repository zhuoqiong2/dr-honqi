package com.dr.driver.common.common.context;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AppUserContext {
    // 用 ThreadLocal 存储用户ID（基础类型，无依赖）
    private static final ThreadLocal<Long> USER_ID_THREAD_LOCAL = new ThreadLocal<>();
    // 存储用户名
    private static final ThreadLocal<String> USERNAME_THREAD_LOCAL = new ThreadLocal<>();
    // 存储用户信息
    private static final ThreadLocal<Map<String, Object>> USER_INFO_THREAD_LOCAL = ThreadLocal.withInitial(ConcurrentHashMap::new);

    // 存储用户ID（避免依赖 service 模块的实体类）
    public static void setUserId(Long userId) {
        USER_ID_THREAD_LOCAL.set(userId);
    }

    // 获取当前用户ID（service 模块可直接使用）
    public static Long getCurrentUserId() {
        return USER_ID_THREAD_LOCAL.get();
    }

    // 存储用户名
    public static void setUsername(String username) {
        USERNAME_THREAD_LOCAL.set(username);
    }

    // 获取当前用户名
    public static String getCurrentUsername() {
        return USERNAME_THREAD_LOCAL.get();
    }

    // 存储用户信息
    public static void setUserInfo(String key, Object value) {
        USER_INFO_THREAD_LOCAL.get().put(key, value);
    }

    // 获取用户信息
    public static Object getUserInfo(String key) {
        return USER_INFO_THREAD_LOCAL.get().get(key);
    }

    // 获取所有用户信息
    public static Map<String, Object> getAllUserInfo() {
        return USER_INFO_THREAD_LOCAL.get();
    }

    // 清除线程变量
    public static void clear() {
        USER_ID_THREAD_LOCAL.remove();
        USERNAME_THREAD_LOCAL.remove();
        USER_INFO_THREAD_LOCAL.remove();
    }
}