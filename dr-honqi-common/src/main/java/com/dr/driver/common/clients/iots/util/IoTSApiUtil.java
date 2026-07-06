package com.dr.driver.common.clients.iots.util;

import com.dr.driver.common.clients.iots.constant.IoTSConstant;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

/**
 * IoT设备服务 API工具类
 */
@Slf4j
public class IoTSApiUtil {

    /**
     * 构建完整URL
     */
    public static String buildUrl(String endpoint) {
        return IoTSConstant.BASE_URL + endpoint;
    }

    /**
     * 构建带Token参数的URL
     */
    public static String buildUrlWithToken(String endpoint) {
        return IoTSConstant.BASE_URL + endpoint + "?" + IoTSConstant.TOKEN_PARAM;
    }

    /**
     * 验证响应是否成功
     */
    public static boolean isSuccess(Map<String, Object> response) {
        if (response == null) {
            return false;
        }
        Object success = response.get("Success");
        return success != null && Boolean.TRUE.equals(success);
    }

    /**
     * 获取错误消息
     */
    public static String getErrorMsg(Map<String, Object> response) {
        if (response == null) {
            return "响应为空";
        }
        Object resultMsg = response.get("ResultMsg");
        return resultMsg != null ? resultMsg.toString() : "未知错误";
    }
}
