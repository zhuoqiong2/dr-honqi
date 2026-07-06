package com.dr.driver.common.clients.charginghub.model.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 查询计划列表请求
 */
@Data
public class ChargingHubPlanListRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 客户端标识符
     */
    @JsonProperty("clientId")
    private String clientId;

    /**
     * 默认为null。如果为null，返回所有计划；如果为true，仅返回活跃计划
     */
    @JsonProperty("active")
    private Boolean active;
}