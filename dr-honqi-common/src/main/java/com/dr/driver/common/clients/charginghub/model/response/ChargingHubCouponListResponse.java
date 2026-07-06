package com.dr.driver.common.clients.charginghub.model.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 优惠券列表响应
 */
@Data
public class ChargingHubCouponListResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 符合标准的优惠券列表
     */
    @JsonProperty("list")
    private List<ChargingHubCouponDetailResponse> list;

    /**
     * 当前页码
     */
    @JsonProperty("page")
    private Integer page;

    /**
     * 当前每页限制数
     */
    @JsonProperty("limit")
    private Integer limit;

    /**
     * 记录总数
     */
    @JsonProperty("total")
    private Integer total;
}
