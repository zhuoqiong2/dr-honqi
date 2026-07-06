package com.dr.driver.service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 支付请求DTO
 */
@Data
public class PaymentRequestDTO {

    @Schema(description = "支付通道编码")
    private String channelCode;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "交易金额")
    private BigDecimal amount;

    @Schema(description = "交易类型：0=充值，1=提现")
    private Integer tradeType;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "商品描述")
    private String description;

    @Schema(description = "回调地址")
    private String notifyUrl;

    @Schema(description = "退款单号")
    private String refundNo;

    @Schema(description = "退款原因")
    private String refundReason;

}
