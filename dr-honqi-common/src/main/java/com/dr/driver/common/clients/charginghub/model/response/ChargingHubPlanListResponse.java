package com.dr.driver.common.clients.charginghub.model.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 计划列表响应
 */
@Data
public class ChargingHubPlanListResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 符合标准的计划列表
     */
    @JsonProperty("list")
    private List<ChargingHubPlanItemResponse> list;
}
