package com.dr.driver.common.common.dto.request.admin;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * 添加车辆请求参数
 */
@Data
@Schema(description = "添加车辆请求参数")
public class AddVehicleRequest {

    // 车辆信息
    @Schema(description = "车辆品牌")
    @NotBlank(message = "车辆品牌不能为空")
    private String vehicleBrand;

    @Schema(description = "车辆型号")
    @NotBlank(message = "车辆型号不能为空")
    private String vehicleModel;

    @Schema(description = "车牌")
    @NotBlank(message = "车牌号不能为")
    private String licensePlate;

    @Schema(description = "车辆颜色")
    @NotBlank(message = "车辆颜色不能为空")
    private String vehicleColor;

    @Schema(description = "车辆VIN")
    @NotBlank(message = "车辆VIN码不能为")
    private String vehicleVin;

    @Schema(description = "动力类型=燃油车，1=电动")
    @NotNull(message = "动力类型不能为空")
    private Integer vehicleType;

    @Schema(description = "车型分类")
    @NotBlank(message = "车型分类不能为空")
    private String vehicleCategory;

    @Schema(description = "购置时间")
    @NotNull(message = "购置时间不能为空")
    private LocalDateTime purchaseTime;

    @Schema(description = "保险到期时间")
    @NotNull(message = "保险到期时间不能为空")
    private LocalDateTime insuranceExpireTime;

    @Schema(description = "续航里程（公里，电动车）")
    private Integer drivingRange;

    @Schema(description = "每小时租")
    private Double rentalPricePerHour;

    @Schema(description = "每天租金")
    private Double rentalPricePerDay;

    @Schema(description = "车辆照片URL")
    private String vehiclePhotoUrl;

    // 车主信息
    @Schema(description = "车主中文")
    @NotBlank(message = "车主中文名不能为")
    private String zhName;

    @Schema(description = "车主英文")
    @NotBlank(message = "车主英文名不能为")
    private String engName;

    @Schema(description = "WhatsApp号码")
    private String wapp;

    @Schema(description = "联系电话")
    @NotBlank(message = "联系电话不能为空")
    private String phone;

    // 加密相关
    @Schema(description = "加密签名")
    @NotBlank(message = "加密签名不能为空")
    private String signature;

    @Schema(description = "时间")
    @NotNull(message = "时间戳不能为")
    private Long timestamp;
}

