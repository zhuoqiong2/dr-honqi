package com.dr.driver.common.clients.charginghub.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

/**
 * 充电中心(Charging Hub) API 工具类
 * 用于生成和校验API请求的校验和
 */
@Slf4j
public class ChargingHubApiUtil {

    /**
     * 生成校验和
     *
     * @param payload    请求体Map
     * @param clientKey  客户端密钥
     * @param timestamp  Unix时间戳（秒）
     * @return 校验和（32位十六进制字符串）
     */
    public static String generateChecksum(Map<String, Object> payload, String clientKey, long timestamp) {
        try {
            // 1. 将请求体转换为URL编码字符串（按字母顺序排序）
            String urlEncodedPayload = convertToUrlEncodedPayload(payload);

            // 2. 将空格编码从 "+" 替换为 "%20"
            urlEncodedPayload = urlEncodedPayload.replace("+", "%20");
            log.error("URL编码字符串: {}", urlEncodedPayload);

            // 3. 按文档公式直接拼接clientKey和timestamp（不加前缀）
            // 去除clientKey首尾空格
            String combined = urlEncodedPayload + clientKey.trim() + timestamp;
            log.error("连接后的字符串: {}", combined);

            // 4. 对连接后的字符串应用MD5算法
            return md5(combined);
        } catch (Exception e) {
            log.error("生成校验和失败: payload={}, clientKey={}, timestamp={}", payload, clientKey, timestamp, e);
            return null;
        }
    }

    /**
     * 验证校验和
     *
     * @param payload      请求体Map
     * @param clientKey    客户端密钥
     * @param timestamp    Unix时间戳（秒）
     * @param checksum     待验证的校验和
     * @return 是否验证通过
     */
    public static boolean verifyChecksum(Map<String, Object> payload, String clientKey, long timestamp, String checksum) {
        if (!StringUtils.hasText(checksum)) {
            return false;
        }
        String generatedChecksum = generateChecksum(payload, clientKey, timestamp);
        return checksum.equalsIgnoreCase(generatedChecksum);
    }

    /**
     * 检查时间戳是否有效（防止重放攻击）
     * 默认5分钟内的请求有效
     *
     * @param timestamp Unix时间戳（秒）
     * @return 是否有效
     */
    public static boolean isValidTimestamp(long timestamp) {
        return isValidTimestamp(timestamp, 5 * 60);
    }

    /**
     * 检查时间戳是否有效（自定义时间窗口）
     *
     * @param timestamp   Unix时间戳（秒）
     * @param timeWindow  时间窗口（秒）
     * @return 是否有效
     */
    public static boolean isValidTimestamp(long timestamp, int timeWindow) {
        long now = System.currentTimeMillis() / 1000;
        return Math.abs(now - timestamp) <= timeWindow;
    }

    /**
     * 获取当前Unix时间戳（秒）
     *
     * @return Unix时间戳
     */
    public static long getCurrentTimestamp() {
        return System.currentTimeMillis() / 1000;
    }

    /**
     * 将请求体Map转换为URL编码字符串（保持插入顺序，用于Webhook）
     * 按文档顺序: couponId, referenceId, status, modifiedTs, timestamp
     *
     * @param payload 请求体Map
     * @return URL编码字符串
     */
    public static String convertToUrlEncodedPayload(Map<String, Object> payload) throws UnsupportedEncodingException {
        if (payload == null || payload.isEmpty()) {
            return "";
        }

        // 保持插入顺序，不排序
        StringBuilder sb = new StringBuilder();
        boolean first = true;

        for (Map.Entry<String, Object> entry : payload.entrySet()) {
            if (!first) {
                sb.append("&");
            }
            String key = entry.getKey();
            Object value = entry.getValue();
            String valueStr = value != null ? String.valueOf(value) : "";
            // 使用UTF-8编码，并将+替换为%20（按文档要求）
            String encodedKey = URLEncoder.encode(key, "UTF-8").replace("+", "%20");
            String encodedValue = URLEncoder.encode(valueStr, "UTF-8").replace("+", "%20");
            sb.append(encodedKey);
            sb.append("=");
            sb.append(encodedValue);
            first = false;
        }

        return sb.toString();
    }

    /**
     * MD5加密
     *
     * @param input 输入字符串
     * @return 32位十六进制MD5值
     */
    public static String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] messageDigest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : messageDigest) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            log.error("MD5加密失败: {}", input, e);
            return null;
        }
    }

    /**
     * 生成Webhook校验和
     *
     * @param payload    Webhook负载
     * @param clientKey  客户端密钥
     * @return 校验和
     */
    public static String generateWebhookChecksum(Map<String, Object> payload, String clientKey) {
        try {
            String urlEncodedPayload = convertToUrlEncodedPayload(payload);
            String combined = urlEncodedPayload + clientKey;
            return md5(combined);
        } catch (Exception e) {
            log.error("生成Webhook校验和失败: payload={}, clientKey={}", payload, clientKey, e);
            return null;
        }
    }

    /**
     * 生成Webhook校验和（带timestamp）
     *
     * @param payload    Webhook负载
     * @param clientKey  客户端密钥
     * @param timestamp  时间戳
     * @return 校验和
     */
    public static String generateWebhookChecksum(Map<String, Object> payload, String clientKey, long timestamp) {
        try {
            // 使用和API请求一样的算法: payload + clientKey + timestamp
            String urlEncodedPayload = convertToUrlEncodedPayload(payload);
            urlEncodedPayload = urlEncodedPayload.replace("+", "%20");
            log.error("Callback URL编码字符串: {}", urlEncodedPayload);

            String combined = urlEncodedPayload + clientKey.trim() + timestamp;
            log.error("Callback 连接后的字符串: {}", combined);
            String result = md5(combined);
            log.error("Callback checksum: {}", result);
            return result;
        } catch (Exception e) {
            log.error("生成Webhook校验和失败: payload={}, clientKey={}, timestamp={}", payload, clientKey, timestamp, e);
            return null;
        }
    }

    /**
     * 验证Webhook校验和
     *
     * @param payload    Webhook负载
     * @param clientKey  客户端密钥
     * @param checksum   待验证的校验和
     * @return 是否验证通过
     */
    public static boolean verifyWebhookChecksum(Map<String, Object> payload, String clientKey, String checksum) {
        if (!StringUtils.hasText(checksum)) {
            return false;
        }
        String generatedChecksum = generateWebhookChecksum(payload, clientKey);
        return checksum.equalsIgnoreCase(generatedChecksum);
    }

    /**
     * 验证Webhook校验和（带timestamp）
     *
     * @param payload    Webhook负载
     * @param clientKey  客户端密钥
     * @param timestamp 时间戳
     * @param checksum  待验证的校验和
     * @return 是否验证通过
     */
    public static boolean verifyWebhookChecksum(Map<String, Object> payload, String clientKey, long timestamp, String checksum) {
        if (!StringUtils.hasText(checksum)) {
            return false;
        }
        String generatedChecksum = generateWebhookChecksum(payload, clientKey, timestamp);
        return checksum.equalsIgnoreCase(generatedChecksum);
    }
}
