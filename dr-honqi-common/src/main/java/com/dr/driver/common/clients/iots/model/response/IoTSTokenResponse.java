package com.dr.driver.common.clients.iots.model.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * IoT设备服务-令牌响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class IoTSTokenResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private String Access_Token;
    private Long Expires_In;
    private Boolean Success;
    private String ResultMsg;

    public String getAccessToken() {
        return Access_Token == null ? "" : Access_Token;
    }
}
