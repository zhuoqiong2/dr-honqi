package com.dr.driver.common.common.dto.response.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 添加车辆响应参数
 */
@Data
@Schema(description = "添加车辆响应参数")
public class AddVehicleResponse {

    @Schema(description = "车辆ID")
    private Long vehicleId;

    @Schema(description = "车主ID")
    private Long ownerId;

    @Schema(description = "操作结果")
    private boolean success;

    @Schema(description = "消息")
    private String message;
}

