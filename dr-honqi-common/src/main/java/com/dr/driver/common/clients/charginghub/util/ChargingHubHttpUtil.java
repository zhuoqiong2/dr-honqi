package com.dr.driver.common.clients.charginghub.util;

import com.dr.driver.common.clients.charginghub.model.response.ChargingHubApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/**
 * 充电中心(Charging Hub) HTTP请求工具类
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChargingHubHttpUtil {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    /**
     * POST请求
     *
     * @param baseUrl    基础URL
     * @param endpoint   端点
     * @param payload    请求体
     * @param headers    请求头
     * @return 响应结果
     */
    public String post(String baseUrl, String endpoint, Map<String, Object> payload, Map<String, String> headers) {
        String url = buildUrl(baseUrl, endpoint);
        log.info("Charging Hub API POST: url={}, payload={}", url, payload);

        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.setContentType(MediaType.APPLICATION_JSON);
        if (headers != null) {
            headers.forEach(httpHeaders::add);
        }

        HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(payload, httpHeaders);
        ResponseEntity<String> response = restTemplate.postForEntity(url, requestEntity, String.class);

        String body = response.getBody();
        log.info("Charging Hub API RESPONSE: {}", body);
        return body;
    }

    /**
     * GET请求
     *
     * @param baseUrl    基础URL
     * @param endpoint   端点
     * @param params    查询参数
     * @param headers    请求头
     * @return 响应结果
     */
    public String get(String baseUrl, String endpoint, Map<String, String> params, Map<String, String> headers) {
        String url = buildUrl(baseUrl, endpoint);
        log.info("Charging Hub API GET: url={}, params={}", url, params);

        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(url);
        if (params != null) {
            params.forEach((k, v) -> {
                if (v != null && !v.trim().isEmpty()) {
                    builder.queryParam(k, v.trim());
                }
            });
        }

        HttpHeaders httpHeaders = new HttpHeaders();
        if (headers != null) {
            headers.forEach(httpHeaders::add);
        }

        HttpEntity<String> requestEntity = new HttpEntity<>(httpHeaders);
        ResponseEntity<String> response = restTemplate.exchange(
                builder.build().toUriString(),
                org.springframework.http.HttpMethod.GET,
                requestEntity,
                String.class
        );

        String body = response.getBody();
        log.info("Charging Hub API RESPONSE: {}", body);
        return body;
    }

    /**
     * 构建完整URL
     */
    private String buildUrl(String baseUrl, String endpoint) {
        return baseUrl + endpoint;
    }

    /**
     * 解析响应
     */
    public <T> ChargingHubApiResponse<T> parseResponse(String responseBody, Class<T> dataClass) {
        try {
            if (dataClass == String.class) {
                // 直接返回字符串数据
                ChargingHubApiResponse<T> response = new ChargingHubApiResponse<>();
                response.setStatus("success");
                response.setData((T) responseBody);
                return response;
            }
            return objectMapper.readValue(responseBody,
                    objectMapper.getTypeFactory().constructParametricType(ChargingHubApiResponse.class, dataClass));
        } catch (Exception e) {
            log.error("解析响应失败: {}", responseBody, e);
            throw new RuntimeException("解析响应失败: " + e.getMessage(), e);
        }
    }
}