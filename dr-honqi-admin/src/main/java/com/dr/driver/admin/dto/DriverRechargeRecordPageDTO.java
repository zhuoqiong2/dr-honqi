package com.dr.driver.admin.dto;

import com.dr.driver.common.common.dto.PageLimit;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 司机充值记录分页DTO
 */
@Data
public class DriverRechargeRecordPageDTO extends PageLimit {

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "支付通道编码")
    private String channelCode;

    @Schema(description = "充值唯一流水号")
    private String rechargeNo;

    @Schema(description = "充值交易状态 0-待支付 1-充值成功 2-充值失败 3-已取消")
    private Integer tradeStatus;

    @Schema(description = "第三方支付平台交易单号")
    private String thirdTradeNo;

    @Schema(description = "操作人")
    private String operator;

}
