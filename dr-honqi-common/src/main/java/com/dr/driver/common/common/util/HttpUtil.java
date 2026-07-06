package com.dr.driver.common.common.util;

import com.dr.driver.common.common.enums.RequestMethodEnum;
import com.dr.driver.common.common.exception.ThirdPartyException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.HashMap;
import java.util.Map;

/**
 * HTTP请求工具类（适配器模式）
 * 统一处理GET/POST_FORM/POST_JSON请求，屏蔽协议差异
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HttpUtil {
    private final RestTemplate restTemplate;

    /**
     * 统一请求入口
     */
    public String request(String url, RequestMethodEnum method, Map<String, String> paramMap) {
        return request(url, method, paramMap, null);
    }

    /**
     * 统一请求入口（支持自定义headers）
     */
    public String request(String url, RequestMethodEnum method, Map<String, String> paramMap, Map<String, String> headers) {
        switch (method) {
            case GET:
                return doGet(url, paramMap, headers);
            case POST_FORM:
                return doPostForm(url, paramMap, headers);
            case POST_JSON:
                return doPostJson(url, paramMap, headers);
            default:
                throw new ThirdPartyException("不支持的请求方式：" + method);
        }
    }

    /**
     * 统一请求入口（自动添加DrLogToken）
     */
    public String requestWithDrLogToken(String url, RequestMethodEnum method, Map<String, String> paramMap) {
        String token = DrLogTokenUtil.login();
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", token);
        return request(url, method, paramMap, headers);
    }

    // GET请求
    private String doGet(String url, Map<String, String> paramMap, Map<String, String> headers) {
        try {
            UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(url);
            if (!CollectionUtils.isEmpty(paramMap)) {
                paramMap.forEach((k, v) -> {
                    if (v != null && !v.trim().isEmpty()) {
                        builder.queryParam(k, v.trim());
                    }
                });
            }
            
            HttpHeaders httpHeaders = new HttpHeaders();
            addCustomHeaders(httpHeaders, headers);
            
            HttpEntity<String> requestEntity = new HttpEntity<>(httpHeaders);
            ResponseEntity<String> response = restTemplate.exchange(
                    builder.build().toUriString(),
                    org.springframework.http.HttpMethod.GET,
                    requestEntity,
                    String.class
            );
            return checkResponse(response);
        } catch (Exception e) {
            throw new ThirdPartyException("GET请求失败：" + url, e);
        }
    }

    // POST表单请求
    private String doPostForm(String url, Map<String, String> paramMap, Map<String, String> headers) {
        try {
            HttpHeaders httpHeaders = new HttpHeaders();
            httpHeaders.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            addCustomHeaders(httpHeaders, headers);
            
            MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
            paramMap.forEach((k, v) -> formData.add(k, v));
            HttpEntity<MultiValueMap<String, String>> requestEntity = new HttpEntity<>(formData, httpHeaders);
            ResponseEntity<String> response = restTemplate.postForEntity(url, requestEntity, String.class);
            return checkResponse(response);
        } catch (Exception e) {
            throw new ThirdPartyException("POST_FORM请求失败：" + url, e);
        }
    }

    // POST JSON请求
    private String doPostJson(String url, Map<String, String> paramMap, Map<String, String> headers) {
        try {
            HttpHeaders httpHeaders = new HttpHeaders();
            httpHeaders.setContentType(MediaType.APPLICATION_JSON);
            addCustomHeaders(httpHeaders, headers);
            
            HttpEntity<Map<String, String>> requestEntity = new HttpEntity<>(paramMap, httpHeaders);
            ResponseEntity<String> response = restTemplate.postForEntity(url, requestEntity, String.class);
            return checkResponse(response);
        } catch (Exception e) {
            throw new ThirdPartyException("POST_JSON请求失败：" + url, e);
        }
    }

    // 添加自定义headers
    private void addCustomHeaders(HttpHeaders headers, Map<String, String> customHeaders) {
        if (!CollectionUtils.isEmpty(customHeaders)) {
            customHeaders.forEach(headers::add);
        }
    }

    // 响应结果校验
    private String checkResponse(ResponseEntity<String> response) {
        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
            return response.getBody();
        }
        throw new ThirdPartyException("第三方接口响应失败，状态码：" + response.getStatusCode());
    }
}
