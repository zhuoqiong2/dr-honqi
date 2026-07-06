package com.dr.driver.common.common.dto.request.app;

import com.dr.driver.common.common.dto.request.PageRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单列表查询请求
 */
@Data
@Schema(description = "订单列表查询请求")
public class AppOrderListRequest extends PageRequest {

    @Schema(description = "车牌号（模糊查询）")
    private String licensePlate;

    @Schema(description = "订单状态（0-运行中，1-已结单）")
    private Integer orderStatus;

    @Schema(description = "结算状态（1-已pos结算，2-未pos结算，3-已里程结算，4-未里程结算）")
    private Integer settleStatus;

    @Schema(description = "开工时间-开始")
    private LocalDateTime startPickupTime;

    @Schema(description = "开工时间-结束")
    private LocalDateTime endPickupTime;

    @Schema(description = "收工时间-开始")
    private LocalDateTime startReturnTime;

    @Schema(description = "收工时间-结束")
    private LocalDateTime endReturnTime;
}