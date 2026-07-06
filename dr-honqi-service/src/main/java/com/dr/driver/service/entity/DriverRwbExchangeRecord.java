package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * RWB兑换记录表
 */
@Data
@TableName("driver_rwb_exchange_record")
@Schema(description = "RWB兑换记录表")
public class DriverRwbExchangeRecord {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "兑换使用的RWB数量")
    private BigDecimal exchangeRwbAmount;

    @Schema(description = "兑换获得的电量度数")
    private BigDecimal exchangeKwhAmount;

    @Schema(description = "兑换时的汇率(RWB/度)")
    private BigDecimal exchangeRate;

    @Schema(description = "兑换月份(YYYYMM)")
    private String exchangeMonth;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
