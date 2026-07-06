package com.dr.driver.common.clients.charginghub.model.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 计划项响应
 */
@Data
public class ChargingHubPlanItemResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 定义的优惠券单位
     */
    @JsonProperty("unit")
    private String unit;

    /**
     * 定义的优惠券数值
     */
    @JsonProperty("value")
    private Integer value;

    /**
     * 定义的该优惠券类型的总配额，如果无限，值为null
     */
    @JsonProperty("total")
    private Integer total;

    /**
     * 该优惠券类型的剩余配额，如果无限，值为null
     */
    @JsonProperty("remaining")
    private Integer remaining;

    /**
     * true表示该优惠券不是预付费套餐，且该计划没有配额限制
     */
    @JsonProperty("isUnlimited")
    private Boolean isUnlimited;

    /**
     * 计划创建的Unix时间戳
     */
    @JsonProperty("createTs")
    private Long createTs;

    /**
     * 计划最后修改的Unix时间戳
     */
    @JsonProperty("modifiedTs")
    private Long modifiedTs;
}
