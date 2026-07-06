package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * RWB综合表（用于前端展示）
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("driver_rwb_summary")
@Schema(description = "RWB综合表（用于前端展示）")
public class DriverRwbSummary implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "司机姓名")
    private String driverName;

    @Schema(description = "司机电话")
    private String driverPhone;

    @Schema(description = "计算日期，格式YYYY-MM-DD")
    private String calculateDate;

    @Schema(description = "里程挖矿RWB")
    private Integer mileageMiningRwb;

    @Schema(description = "POS交易挖矿RWB")
    private Integer posMiningRwb;

    @Schema(description = "换电站奖励RWB")
    private Integer batterySwapRewardRwb;

    @Schema(description = "成就奖励RWB")
    private Integer achievementRewardRwb;

    @Schema(description = "连续工作加成RWB")
    private Integer continuousWorkBonusRwb;

    @Schema(description = "当月总产出RWB")
    private BigDecimal totalOutputRwb;

    @Schema(description = "当月总收益RWB")
    private BigDecimal totalIncomeRwb;

    @Schema(description = "等级倍率")
    private BigDecimal levelMultiplier;

    @Schema(description = "质素系数")
    private BigDecimal qualityCoefficient;

    @Schema(description = "昨日总RWB")
    private BigDecimal lastDayRwb;

    @Schema(description = "同步到用户的RWB数量")
    private BigDecimal syncedRwbBalance;

    @Schema(description = "充电次数")
    private Integer chargeCount;

    @Schema(description = "换电次数")
    private Integer swapCount;

    @Schema(description = "充电金额")
    private BigDecimal chargeAmount;

    @Schema(description = "换电金额")
    private BigDecimal swapAmount;

    @Schema(description = "行驶里程")
    private BigDecimal mileage;

    @Schema(description = "出勤次数")
    private Integer workCount;

    @Schema(description = "POS交易次数")
    private Integer posCount;

    @Schema(description = "POS交易金额")
    private BigDecimal posAmount;

    @Schema(description = "连续安全驾驶里程(km)")
    private BigDecimal continuousSafeMileage;

    @Schema(description = "开始计算时间")
    private LocalDateTime calcStartTime;

    @Schema(description = "结束计算时间")
    private LocalDateTime calcEndTime;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

}
