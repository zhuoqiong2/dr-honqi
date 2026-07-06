package com.dr.driver.common.clients.dragonrisehk.util;

import com.dr.driver.common.clients.dragonrisehk.constant.AppApiConstant;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

/**
 * App服务 API工具类
 */
@Slf4j
public class AppApiUtil {

    /**
     * 构建完整URL
     */
    public static String buildUrl(String endpoint) {
        return AppApiConstant.BASE_URL + endpoint;
    }

    /**
     * 验证响应是否成功
     */
    public static boolean isSuccess(Map<String, Object> response) {
        if (response == null) {
            return false;
        }
        Object success = response.get("success");
        if (success instanceof Boolean) {
            return Boolean.TRUE.equals(success);
        }
        if (success instanceof String) {
            return "true".equalsIgnoreCase(success.toString());
        }
        return false;
    }

    /**
     * 获取错误消息
     */
    public static String getErrorMsg(Map<String, Object> response) {
        if (response == null) {
            return "响应为空";
        }
        Object message = response.get("message");
        return message != null ? message.toString() : "未知错误";
    }

    /**
     * 获取响应数据
     */
    public static Object getData(Map<String, Object> response) {
        if (response == null) {
            return null;
        }
        return response.get("data");
    }
}
