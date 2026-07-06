package com.dr.driver.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 地点信息DTO
 */
@Data
@Schema(description = "地点信息")
public class LocationDTO implements Serializable {

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "地点名称")
    private String name;

    @Schema(description = "详细地址")
    private String address;

    @Schema(description = "经度")
    private BigDecimal longitude;

    @Schema(description = "纬度")
    private BigDecimal latitude;

    @Schema(description = "类型：0-充电桩，1-维修站，2-回收站")
    private Integer type;

    @Schema(description = "类型名称")
    private String typeName;
}