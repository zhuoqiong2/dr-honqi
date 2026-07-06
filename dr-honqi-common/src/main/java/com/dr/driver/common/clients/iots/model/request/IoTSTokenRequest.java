package com.dr.driver.common.clients.iots.model.request;

import lombok.Data;

import java.io.Serializable;

/**
 * IoT设备服务-获取令牌请求
 */
@Data
public class IoTSTokenRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 令牌参数（可选，默认 HKSD）
     */
    private String tokenParam = "HKSD";
}
