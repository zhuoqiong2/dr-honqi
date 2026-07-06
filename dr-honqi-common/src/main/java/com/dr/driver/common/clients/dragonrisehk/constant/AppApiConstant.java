package com.dr.driver.common.clients.dragonrisehk.constant;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * App服务 API常量
 */
@Data
@Component
public class AppApiConstant {

    /**
     * 测试环境API基础URL
     */
    public static final String BASE_URL_TEST = "http://owner_uat.dragonrise.io";

    /**
     * 生产环境API基础URL
     */
    public static final String BASE_URL_PROD = "https://app.dragonrise.io";

    /**
     * 当前环境API基础URL（可通过配置覆盖）
     */
    public static String BASE_URL;

    /**
     * API端点
     */
    public static final String ENDPOINT_VIEW_VEHICLE = "/TridentAPI/realtime";
    public static final String ENDPOINT_RWA_CAPTURE_FACE = "/rwa/napshot";
    public static final String ENDPOINT_HISTORICAL_DATA = "/his_data/historical_data";
    public static final String ENDPOINT_NTC_VID = "/rwa/ntc-vid";
    public static final String ENDPOINT_POS_METER = "/pos/pos-meter";
    public static final String ENDPOINT_VID_TXN = "/pos/vid-txn";

    /**
     * 通过Setter注入配置
     */
    @Value("${dr-hk.api.base-url:}")
    public void setBaseUrl(String baseUrl) {
        if (baseUrl != null && !baseUrl.isEmpty()) {
            AppApiConstant.BASE_URL = baseUrl;
        } else {
            AppApiConstant.BASE_URL = BASE_URL_PROD;
        }
    }
}