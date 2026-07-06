package com.dr.driver.common.clients.charginghub.model.webhook;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Webhook优惠券变更请求
 */
@Data
public class ChargingHubWebhookRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 生成优惠券的全局唯一标识符
     */
    @JsonProperty("couponId")
    private String couponId;

    /**
     * 供客户端内部使用
     */
    @JsonProperty("referenceId")
    private String referenceId;

    /**
     * 使用该优惠券的充电会话的实际用量（若未使用则为null）
     */
    @JsonProperty("usage")
    private BigDecimal usage;

    /**
     * 优惠券状态：ACTIVE, EXPIRED, USED, REVOKED, VOID
     */
    @JsonProperty("status")
    private String status;

    /**
     * 优惠券最后修改的Unix时间戳
     */
    @JsonProperty("modifiedTs")
    private Long modifiedTs;

    /**
     * 发送请求时的Unix时间戳
     */
    @JsonProperty("timestamp")
    private Long timestamp;

    /**
     * Charging Hub使用MD5算法对Webhook负载和clientKey生成的签名
     */
    @JsonProperty("checksum")
    private String checksum;
}