package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 司机每日RWB产出记录表
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("driver_rwb_daily")
@Schema(description = "司机每日RWB产出记录表")
public class DriverRwbDaily implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "计算日期")
    private LocalDate calculateDate;

    @Schema(description = "行驶里程(km)")
    private BigDecimal mileage;

    @Schema(description = "POS电子支付交易额(HKD)")
    private BigDecimal posAmount;

    @Schema(description = "POS电子支付笔数")
    private Integer posCount;

    @Schema(description = "出勤次数（订单数）")
    private Integer orderCount;

    @Schema(description = "换电次数")
    private Integer batterySwapCount;

    @Schema(description = "等级倍率")
    private BigDecimal levelMultiplier;

    @Schema(description = "质素系数")
    private BigDecimal qualityCoefficient;

    @Schema(description = "里程挖矿RWB")
    private BigDecimal mileageMiningRwb;

    @Schema(description = "POS交易挖矿RWB")
    private BigDecimal posMiningRwb;

    @Schema(description = "换电奖励RWB")
    private BigDecimal batterySwapRewardRwb;

    @Schema(description = "成就奖励RWB")
    private BigDecimal achievementRewardRwb;

    @Schema(description = "当日总RWB")
    private BigDecimal totalRwb;

    @Schema(description = "综合评分（车厢环境+安全驾驶）")
    private BigDecimal compositeScore;

    @Schema(description = "连续安全驾驶里程(km)")
    private BigDecimal continuousSafeMileage;

    @Schema(description = "开始计算时间（该天分割记录的最早开始时间）")
    private LocalDateTime calcStartTime;

    @Schema(description = "结束计算时间（该天分割记录的最晚结束时间）")
    private LocalDateTime calcEndTime;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
