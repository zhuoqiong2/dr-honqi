package com.dr.driver.service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 提现请求DTO
 */
@Data
public class WithdrawRequestDTO {

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "支付通道编码")
    private String channelCode;

    @Schema(description = "提现金额")
    private BigDecimal withdrawAmount;

    @Schema(description = "操作人")
    private String operator;

    @Schema(description = "备注")
    private String remark;

}
