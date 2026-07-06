package com.dr.driver.service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;

/**
 * 提现响应DTO
 */
@Data
public class WithdrawResponseDTO {

    @Schema(description = "是否成功")
    private boolean success;

    @Schema(description = "响应码")
    private String code;

    @Schema(description = "响应消息")
    private String message;

    @Schema(description = "提现单号")
    private String withdrawNo;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "提现金额")
    private BigDecimal withdrawAmount;

    @Schema(description = "支付通道编码")
    private String channelCode;

    @Schema(description = "提现交易状态")
    private Integer tradeStatus;

    @Schema(description = "第三方支付平台交易单号")
    private String thirdTradeNo;

    @Schema(description = "第三方交易完成时间")
    private LocalDateTime tradeCompleteTime;

    @Schema(description = "操作人")
    private String operator;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

}
