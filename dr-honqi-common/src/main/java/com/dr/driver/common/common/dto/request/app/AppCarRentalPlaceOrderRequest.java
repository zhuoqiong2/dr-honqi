package com.dr.driver.common.common.dto.request.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AppCarRentalPlaceOrderRequest {

    @Schema(description = "车辆ID")
    private Long vehicleId;

    @Schema(description = "托管车行ID")
    private Long shopId;

    @Schema(description = "预计取车时间")
    private String expectPickupTime;

//    @Schema(description = "实际取车时间")
//    private String actualPickupTime;

    @Schema(description = "预计还车时间")
    private String expectReturnTime;

//    @Schema(description = "实际还车时间")
//    private String actualReturnTime;

    @Schema(description = "实际租车时长（小时）")
    private BigDecimal rentalDuration;

//    @Schema(description = "行驶里程（公里）")
//    private BigDecimal drivingMileage;

    @Schema(description = "总租金（元）")
    private BigDecimal totalRent;
}
