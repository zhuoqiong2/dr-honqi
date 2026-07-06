package com.dr.driver.service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

/**
 * 支付响应DTO
 */
@Data
public class PaymentResponseDTO {

    @Schema(description = "是否成功")
    private boolean success;

    @Schema(description = "响应码")
    private String code;

    @Schema(description = "响应消息")
    private String message;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "第三方交易单号")
    private String thirdTradeNo;

    @Schema(description = "支付跳转URL")
    private String payUrl;

    @Schema(description = "支付状态")
    private String payStatus;

    @Schema(description = "附加参数")
    private Map<String, Object> extra;

}
