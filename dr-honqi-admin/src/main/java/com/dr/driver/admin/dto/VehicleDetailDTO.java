package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 车辆详情DTO
 */
@Data
@Schema(description = "车辆详情DTO")
public class VehicleDetailDTO {

    @Schema(description = "车辆ID")
    private Long id;

    @Schema(description = "所属车主ID")
    private Long ownerId;

    @Schema(description = "托管车行ID")
    private Long shopId;

    @Schema(description = "车辆品牌")
    private String vehicleBrand;

    @Schema(description = "车辆型号")
    private String vehicleModel;

    @Schema(description = "车牌号")
    private String licensePlate;

    @Schema(description = "车辆颜色")
    private String vehicleColor;

    @Schema(description = "车辆VIN码")
    private String vehicleVin;

    @Schema(description = "动力类型：0=燃油车，1=电动车")
    private Integer vehicleType;

    @Schema(description = "车型分类")
    private String vehicleCategory;

    @Schema(description = "状态：0=可租，1=已租，2=不可出租，3=已取回")
    private Integer vehicleStatus;

    @Schema(description = "购置时间")
    private LocalDateTime purchaseTime;

    @Schema(description = "保险到期时间")
    private LocalDateTime insuranceExpireTime;

    @Schema(description = "续航里程（公里，电动车）")
    private Integer drivingRange;

    @Schema(description = "每小时租金")
    private BigDecimal rentalPricePerHour;

    @Schema(description = "每天租金")
    private BigDecimal rentalPricePerDay;

    @Schema(description = "车辆照片URL")
    private String vehiclePhotoUrl;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;

    @Schema(description = "状态：0=禁用，1=启用")
    private Integer status;
}
