package com.dr.driver.admin.dto;

import com.dr.driver.common.common.dto.PageLimit;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 车辆管理分页DTO
 */
@Data
public class VehiclePageDTO extends PageLimit {

    @Schema(description = "车辆编号")
    private String vehicleCode;

    @Schema(description = "车辆名称")
    private String vehicleName;

    @Schema(description = "车辆状态：0-可租，1-已租，2-维护中，3-已报废")
    private Integer vehicleStatus;

    @Schema(description = "车行ID")
    private Long shopId;

} 
