package com.dr.driver.common.common.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * API加密工具类
 */
public class ApiEncryptionUtil {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final String SECRET_KEY = "DRIVER_API_SECRET_KEY";

    /**
     * 生成签名
     * @param data 需要签名的数据
     * @param timestamp 时间戳
     * @return 签名
     * @throws NoSuchAlgorithmException 无此算法异常
     * @throws InvalidKeyException 无效密钥异常
     */
    public static String generateSignature(String data, long timestamp) throws NoSuchAlgorithmException, InvalidKeyException {
        String message = data + "|" + timestamp;
        SecretKeySpec secretKeySpec = new SecretKeySpec(SECRET_KEY.getBytes(StandardCharsets.UTF_8), HMAC_SHA256);
        Mac mac = Mac.getInstance(HMAC_SHA256);
        mac.init(secretKeySpec);
        byte[] signatureBytes = mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(signatureBytes);
    }

    /**
     * 验证签名
     * @param data 需要验证的数据
     * @param timestamp 时间戳
     * @param signature 签名
     * @return 是否验证通过
     * @throws NoSuchAlgorithmException 无此算法异常
     * @throws InvalidKeyException 无效密钥异常
     */
    public static boolean verifySignature(String data, long timestamp, String signature) throws NoSuchAlgorithmException, InvalidKeyException {
        String generatedSignature = generateSignature(data, timestamp);
        return generatedSignature.equals(signature);
    }

    /**
     * 检查时间戳是否有效（5分钟内）
     * @param timestamp 时间戳
     * @return 是否有效
     */
    public static boolean isValidTimestamp(long timestamp) {
        long now = System.currentTimeMillis();
        long fiveMinutes = 5 * 60 * 1000;
        return Math.abs(now - timestamp) <= fiveMinutes;
    }
}
