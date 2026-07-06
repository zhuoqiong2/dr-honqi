package com.dr.driver.common.common.util;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.dr.driver.common.clients.dragonrisehk.constant.AppApiConstant;
import com.dr.driver.common.common.constant.UploadApiConstants;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@Slf4j
public class DrLogTokenUtil {

    // 默认连接超时时间(毫秒)
    private static final int DEFAULT_CONNECT_TIMEOUT = 5000;
    // 默认读取超时时间(毫秒)
    private static final int DEFAULT_READ_TIMEOUT = 10000;

    //用户名
    private static final String BASE_USERNAME = "Dr_SZ";

    //密码
    private static final String BASE_PASSWORD = "kYSQZy57JXmd";

    /**
     * 登录专用方法
     * @return accessToken
     */
    public static String login() {
        // 使用AppApiConstant中配置的基础URL
        String baseUrl = AppApiConstant.BASE_URL != null ? AppApiConstant.BASE_URL : AppApiConstant.BASE_URL_PROD;

        // 构建登录参数
        Map<String, Object> paramMap = new HashMap<>(2);
        paramMap.put("username", BASE_USERNAME);
        paramMap.put("password", BASE_PASSWORD);

        String url = baseUrl + UploadApiConstants.LOGIN;
        // 发送登录请求
        Map<String, Object> resultMap = doPostJson(url, paramMap);
        int statusCode = (int) resultMap.get("statusCode");

        // 验证登录结果
        if (statusCode != 200) {
            throw new RuntimeException("登录失败，状态码: " + statusCode + ", 响应: " + resultMap.get("data"));
        }

        JSONObject data = (JSONObject) resultMap.get("data");
        String accessToken = data.getStr("accessToken");
        if (accessToken == null || accessToken.isEmpty()) {
            throw new RuntimeException("登录响应中未包含有效的accessToken");
        }

        return accessToken;
    }

    /**
     * 发送POST请求（JSON格式）
     * @param url 请求地址
     * @param paramMap 请求参数Map
     * @return 响应结果Map
     */
    public static Map<String, Object> doPostJson(String url, Map<String, Object> paramMap) {
        return doPostJson(url, paramMap, DEFAULT_CONNECT_TIMEOUT, DEFAULT_READ_TIMEOUT, true);
    }

    /**
     * 发送POST请求（JSON格式）
     * @param url 请求地址
     * @param paramMap 请求参数Map
     * @param connectTimeout 连接超时时间(毫秒)
     * @param readTimeout 读取超时时间(毫秒)
     * @param followRedirects 是否跟随重定向
     * @return 响应结果Map
     */
    public static Map<String, Object> doPostJson(String url, Map<String, Object> paramMap,
                                                 int connectTimeout, int readTimeout, boolean followRedirects) {
        HttpURLConnection connection = null;
        try {
            // 创建URL对象
            URL requestUrl = new URL(url);
            connection = (HttpURLConnection) requestUrl.openConnection();

            // 配置连接参数
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setDoOutput(true);
            connection.setDoInput(true);
            connection.setConnectTimeout(connectTimeout);
            connection.setReadTimeout(readTimeout);
            connection.setInstanceFollowRedirects(followRedirects);

            // 转换参数为JSON字符串
            String jsonParam = JSONUtil.toJsonStr(paramMap);
            log.info("发送POST请求，URL: {}, 参数: {}", url, jsonParam);

            // 发送请求
            try (DataOutputStream outputStream = new DataOutputStream(connection.getOutputStream())) {
                byte[] input = jsonParam.getBytes(StandardCharsets.UTF_8);
                outputStream.write(input, 0, input.length);
                outputStream.flush();
            }

            // 获取响应状态码
            int responseCode = connection.getResponseCode();
            log.info("请求响应状态码: {}", responseCode);

            // 处理重定向信息
            String redirectUrl = connection.getHeaderField("Location");
            if (redirectUrl != null) {
                log.info("重定向地址: {}", redirectUrl);
            }

            // 读取响应内容
            String responseBody = readResponseBody(connection, responseCode);
            log.info("响应内容: {}", responseBody);

            // 解析响应结果
            Map<String, Object> resultMap = new HashMap<>(2);
            resultMap.put("statusCode", responseCode);
            resultMap.put("data", JSONUtil.parseObj(responseBody));

            return resultMap;

        } catch (Exception e) {
            log.error("POST请求异常，URL: {}", url, e);
            throw new RuntimeException("HTTP请求失败: " + e.getMessage(), e);
        } finally {
            // 关闭连接
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * 读取响应内容
     */
    private static String readResponseBody(HttpURLConnection connection, int responseCode) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        responseCode == 200 ? connection.getInputStream() : connection.getErrorStream(),
                        StandardCharsets.UTF_8
                )
        )) {
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            return response.toString();
        }
    }
}
