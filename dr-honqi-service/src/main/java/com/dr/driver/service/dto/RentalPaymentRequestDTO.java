package com.dr.driver.service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 租车付款请求DTO
 */
@Data
public class RentalPaymentRequestDTO {

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "付款金额")
    private BigDecimal amount;

    @Schema(description = "付款备注")
    private String remark;

}
