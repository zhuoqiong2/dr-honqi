package com.dr.driver.common.common.dto.response.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 最新订单响应
 */
@Data
@Schema(description = "最新订单响应")
public class DriverLatestOrderResponse {

    @Schema(description = "订单ID")
    private Long orderId;

    @Schema(description = "订单编号")
    private String orderNo;

    @Schema(description = "实际取车时间")
    private LocalDateTime actualPickupTime;

    @Schema(description = "实际还车时间")
    private LocalDateTime actualReturnTime;

    @Schema(description = "营运里程（km）")
    private BigDecimal drivingMileage;

    @Schema(description = "订单状态（0-运行中，1-已结单）")
    private Integer orderStatus;

    @Schema(description = "车牌号")
    private String licensePlate;
}