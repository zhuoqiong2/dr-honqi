package com.dr.driver.service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 充值请求DTO
 */
@Data
public class RechargeRequestDTO {

    @Schema(description = "支付通道编码")
    private String channelCode;

    @Schema(description = "充值金额")
    private BigDecimal rechargeAmount;


}
