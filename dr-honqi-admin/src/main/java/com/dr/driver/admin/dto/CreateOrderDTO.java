package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 批量创建订单DTO
 */
@Data
@Schema(description = "批量创建订单DTO")
public class CreateOrderDTO {

    @Schema(description = "订单列表")
    @NotEmpty(message = "订单列表不能为空")
    private List<OrderItem> orders;

    @Data
    @Schema(description = "订单明细")
    public static class OrderItem {

        @Schema(description = "司机ID")
        @NotNull(message = "司机ID不能为空")
        private Long driverId;

        @Schema(description = "车辆ID")
        @NotNull(message = "车辆ID不能为空")
        private Long vehicleId;

        @Schema(description = "实际取车时间")
        @NotNull(message = "实际取车时间不能为空")
        private LocalDateTime actualPickupTime;

        @Schema(description = "实际还车时间")
        @NotNull(message = "实际还车时间不能为空")
        private LocalDateTime actualReturnTime;

        @Schema(description = "备注")
        private String remarks;
    }
}
