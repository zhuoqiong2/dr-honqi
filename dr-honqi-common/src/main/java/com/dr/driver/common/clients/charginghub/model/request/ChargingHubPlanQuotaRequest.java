package com.dr.driver.common.clients.charginghub.model.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 查询配额请求
 */
@Data
public class ChargingHubPlanQuotaRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 客户端标识符
     */
    @JsonProperty("clientId")
    private String clientId;

    /**
     * 折扣类型：PERCENTAGE, KW, PRICE
     */
    @JsonProperty("unit")
    private String unit;

    /**
     * 对应单位的数值
     */
    @JsonProperty("value")
    private Integer value;
}
