package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 车牌号下拉查询DTO
 */
@Data
@Schema(description = "车牌号下拉查询DTO")
public class LicensePlateQueryDTO {

    @Schema(description = "车牌号（模糊查询）")
    private String licensePlate;
}
