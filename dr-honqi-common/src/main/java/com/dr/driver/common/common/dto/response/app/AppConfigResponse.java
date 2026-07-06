package com.dr.driver.common.common.dto.response.app;

import lombok.Data;

/**
 * App配置响应
 */
@Data
public class AppConfigResponse {

    /**
     * API基础URL
     */
    private String apiBaseUrl;

    /**
     * 文件上传URL
     */
    private String uploadBaseUrl;

    /**
     * 人脸识别服务URL
     */
    private String faceRecognitionUrl;

    /**
     * 当前环境 (dev/test/prod)
     */
    private String environment;
}
