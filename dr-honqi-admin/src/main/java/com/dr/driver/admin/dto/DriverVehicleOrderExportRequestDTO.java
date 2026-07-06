package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 司机租车订单导出请求DTO
 */
@Data
public class DriverVehicleOrderExportRequestDTO {

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "订单状态")
    private Integer orderStatus;

    @Schema(description = "开始时间")
    private String startTime;

    @Schema(description = "结束时间")
    private String endTime;

    @Schema(description = "排除的用户名列表")
    private List<String> excludeUsernames;
}