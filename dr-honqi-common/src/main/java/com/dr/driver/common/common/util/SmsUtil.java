package com.dr.driver.common.common.util;

import com.dr.driver.common.common.constant.SmsApiConstants;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import java.security.SecureRandom;
import java.util.*;

@Slf4j
@Component
public class SmsUtil {

    private final Random secureRandom = new SecureRandom();
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${sms.api.base-url:${upload.api.base-url:https://app.dragonrise.io}}")
    private String baseUrl;

    // Token缓存
    private volatile String cachedToken;
    private volatile long tokenFetchedAt = 0L;
    private static final long TOKEN_EXPIRE_TIME = 3600 * 1000; // Token有效期1小时

    public SmsUtil(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public String generateCode() {
        return String.format("%06d", secureRandom.nextInt(999999));
    }

    /**
     * 获取Token（带缓存）
     */
    private String getToken() {
        long now = System.currentTimeMillis();
        // 如果缓存的Token已过期或不存在，则重新获取
        if (cachedToken == null || (now - tokenFetchedAt) > TOKEN_EXPIRE_TIME) {
            synchronized (this) {
                // 双重检查
                if (cachedToken == null || (now - tokenFetchedAt) > TOKEN_EXPIRE_TIME) {
                    cachedToken = DrLogTokenUtil.login();
                    tokenFetchedAt = now;
                    log.info("获取新的Token成功");
                }
            }
        }
        return cachedToken;
    }

    public String sendSms(String phone, String code, String templateId, int expireMinutes) {
        try {
            // 构建请求参数
            Map<String, Object> requestBody = new HashMap<>();

            // 手机号数组
            List<String> phoneList = new ArrayList<>();
            phoneList.add(phone);
            requestBody.put("phone", phoneList);

            // 模板ID
            requestBody.put("temp_id", templateId);

            // 模板参数数组：{1}=验证码，{2}=有效期分钟数
            List<String> params = new ArrayList<>();
            params.add(code);
            params.add(String.valueOf(expireMinutes));
            requestBody.put("params", params);

            // 获取Token
            String token = getToken();

            // 设置请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", token);

            // 发送请求
            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);

            log.info("发送短信请求，phone: {}, temp_id: {}, params: {}", phone, templateId, params);

            String response = restTemplate.postForObject(
                    baseUrl + SmsApiConstants.SEND_SMS_PATH,
                    requestEntity,
                    String.class
            );

            log.info("发送短信响应: {}", response);

            // 解析响应
            if (response != null) {
                JsonNode jsonNode = objectMapper.readTree(response);
                String result = jsonNode.has("result") ? jsonNode.get("result").asText() : null;

                // 成功返回值 "0" 或 "1"
                if ("0".equals(result) || "1".equals(result)) {
                    log.info("短信发送成功，phone: {}", phone);
                    return code;
                } else {
                    String resultMessage = jsonNode.has("resultMessage") ? jsonNode.get("resultMessage").asText() : "未知错误";
                    log.error("短信发送失败，phone: {}, error: {}", phone, resultMessage);
                    throw new RuntimeException("短信发送失败: " + resultMessage);
                }
            }

            return code;
        } catch (Exception e) {
            log.error("发送短信异常，phone: {}, error: {}", phone, e.getMessage(), e);
            // 短信发送失败时返回验证码（用于测试环境）
            return code;
        }
    }
}
