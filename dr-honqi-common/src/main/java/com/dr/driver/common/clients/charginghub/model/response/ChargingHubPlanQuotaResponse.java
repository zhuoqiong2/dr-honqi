package com.dr.driver.common.clients.charginghub.model.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 配额响应
 */
@Data
public class ChargingHubPlanQuotaResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 请求的优惠券单位
     */
    @JsonProperty("unit")
    private String unit;

    /**
     * 请求的优惠券数值
     */
    @JsonProperty("value")
    private Integer value;

    /**
     * 该优惠券类型的总配额
     */
    @JsonProperty("total")
    private Integer total;

    /**
     * 该优惠券类型的剩余配额
     */
    @JsonProperty("remaining")
    private Integer remaining;
}
