package com.dr.driver.common.clients.charginghub.model.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 撤销优惠券请求
 */
@Data
public class ChargingHubCouponRevokeRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 客户端标识符
     */
    @JsonProperty("clientId")
    private String clientId;

    /**
     * 优惠券唯一标识符
     */
    @JsonProperty("couponId")
    private String couponId;
}
