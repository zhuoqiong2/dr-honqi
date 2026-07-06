package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户免租购买记录表
 */
@Data
@TableName("driver_free_day_purchase")
@Schema(description = "用户免租购买记录表")
public class DriverFreeDayPurchase {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "购买的商品等级：1-6")
    private Integer dayLevel;

    @Schema(description = "消耗的RWB数量")
    private BigDecimal rwbAmount;

    @Schema(description = "兑换的天数")
    private Integer freeDays;

    @Schema(description = "购买月份：YYYYMM")
    private String purchaseMonth;

    @Schema(description = "状态：0=未使用，1=已使用")
    private Integer status;

    @Schema(description = "车牌号（使用时填写）")
    private String licensePlate;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}