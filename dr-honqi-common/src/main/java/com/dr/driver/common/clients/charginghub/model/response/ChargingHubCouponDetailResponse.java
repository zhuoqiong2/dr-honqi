package com.dr.driver.common.clients.charginghub.model.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 优惠券详情响应
 */
@Data
public class ChargingHubCouponDetailResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 生成优惠券的全局唯一标识符
     */
    @JsonProperty("couponId")
    private String couponId;

    /**
     * 分配给优惠券的折扣类型
     */
    @JsonProperty("unit")
    private String unit;

    /**
     * 分配的折扣数值
     */
    @JsonProperty("value")
    private BigDecimal value;

    /**
     * 优惠券生效的Unix时间戳
     */
    @JsonProperty("effectiveFrom")
    private Long effectiveFrom;

    /**
     * 优惠券过期的Unix时间戳
     */
    @JsonProperty("expiryTs")
    private Long expiryTs;

    /**
     * 绑定到此优惠券的电话号码
     */
    @JsonProperty("phone")
    private String phone;

    /**
     * 电话号码的国家代码
     */
    @JsonProperty("countryCode")
    private String countryCode;

    /**
     * 使用该优惠券的充电会话的实际用量
     */
    @JsonProperty("usage")
    private BigDecimal usage;

    /**
     * 优惠券状态：ACTIVE, EXPIRED, USED, REVOKED, VOID
     */
    @JsonProperty("status")
    private String status;

    /**
     * 供客户端内部使用
     */
    @JsonProperty("referenceId")
    private String referenceId;

    /**
     * 如果为true，表示优惠券已被撤销
     */
    @JsonProperty("isRevoked")
    private Boolean isRevoked;

    /**
     * 优惠券创建的Unix时间戳
     */
    @JsonProperty("createTs")
    private Long createTs;

    /**
     * 优惠券最后修改的Unix时间戳
     */
    @JsonProperty("modifiedTs")
    private Long modifiedTs;

    /**
     * 如果优惠券未被撤销，则为null
     */
    @JsonProperty("revokeTs")
    private Long revokeTs;
}
