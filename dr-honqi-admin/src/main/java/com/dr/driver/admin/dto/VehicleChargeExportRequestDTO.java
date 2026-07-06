package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 车辆充电记录导出请求DTO
 */
@Data
public class VehicleChargeExportRequestDTO {

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "类型：1-充电 2-换电")
    private Integer type;

    @Schema(description = "开始时间")
    private String startTime;

    @Schema(description = "结束时间")
    private String endTime;
}