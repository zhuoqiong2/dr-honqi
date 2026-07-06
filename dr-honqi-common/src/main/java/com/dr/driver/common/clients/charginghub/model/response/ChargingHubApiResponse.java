package com.dr.driver.common.clients.charginghub.model.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 充电中心(Charging Hub) API 通用响应
 */
@Data
public class ChargingHubApiResponse<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 状态：success 或 error
     */
    @JsonProperty("status")
    private String status;

    /**
     * 响应数据
     */
    @JsonProperty("data")
    private T data;

    /**
     * 错误代码（错误时返回）
     */
    @JsonProperty("errorCode")
    private String errorCode;

    /**
     * 错误消息（错误时返回）
     */
    @JsonProperty("errorMsg")
    private String errorMsg;

    /**
     * 判断是否成功
     */
    public boolean isSuccess() {
        return "success".equals(status);
    }

    /**
     * 判断是否失败
     */
    public boolean isError() {
        return "error".equals(status);
    }
}
