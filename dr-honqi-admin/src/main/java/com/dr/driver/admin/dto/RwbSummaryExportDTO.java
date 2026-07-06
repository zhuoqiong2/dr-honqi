package com.dr.driver.admin.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * RWB综合导出DTO（包含素质评分）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "RWB综合导出DTO")
public class RwbSummaryExportDTO {

    @ExcelProperty("计算日期")
    @Schema(description = "计算日期")
    private String calculateDate;

    @ExcelProperty("司机用户名")
    @Schema(description = "司机用户名")
    private String driverName;

    @ExcelProperty("司机电话")
    @Schema(description = "司机电话")
    private String driverPhone;

    @ExcelProperty("里程挖矿RWB")
    @Schema(description = "里程挖矿RWB")
    private Integer mileageMiningRwb;

    @ExcelProperty("POS交易挖矿RWB")
    @Schema(description = "POS交易挖矿RWB")
    private Integer posMiningRwb;

    @ExcelProperty("换电站奖励RWB")
    @Schema(description = "换电站奖励RWB")
    private Integer batterySwapRewardRwb;

    @ExcelProperty("成就奖励RWB")
    @Schema(description = "成就奖励RWB")
    private Integer achievementRewardRwb;

    @ExcelProperty("连续工作加成RWB")
    @Schema(description = "连续工作加成RWB")
    private Integer continuousWorkBonusRwb;

    @ExcelProperty("当月总产出RWB")
    @Schema(description = "当月总产出RWB")
    private BigDecimal totalOutputRwb;

    @ExcelProperty("当月总收益RWB")
    @Schema(description = "当月总收益RWB")
    private BigDecimal totalIncomeRwb;

    @ExcelProperty("等级倍率")
    @Schema(description = "等级倍率")
    private BigDecimal levelMultiplier;

    @ExcelProperty("质素系数")
    @Schema(description = "质素系数")
    private BigDecimal qualityCoefficient;

    @ExcelProperty("昨日总RWB")
    @Schema(description = "昨日总RWB")
    private BigDecimal lastDayRwb;

    @ExcelProperty("充电次数")
    @Schema(description = "充电次数")
    private Integer chargeCount;

    @ExcelProperty("换电次数")
    @Schema(description = "换电次数")
    private Integer swapCount;

    @ExcelProperty("充电金额")
    @Schema(description = "充电金额")
    private BigDecimal chargeAmount;

    @ExcelProperty("换电金额")
    @Schema(description = "换电金额")
    private BigDecimal swapAmount;

    // ========== 素质评分字段 ==========

    @ExcelProperty("安全驾驶评分")
    @Schema(description = "安全驾驶评分")
    private Integer safeDrivingScore;

    @ExcelProperty("车厢环境评分")
    @Schema(description = "车厢环境评分")
    private Integer carEnvironmentScore;

    @ExcelProperty("换电站使用评分")
    @Schema(description = "换电站使用评分")
    private Integer powerStationScore;

    @ExcelProperty("出勤活跃度评分")
    @Schema(description = "出勤活跃度评分")
    private Integer attendanceActivityScore;

    @ExcelProperty("总质素评分")
    @Schema(description = "总质素评分")
    private BigDecimal totalQualityScore;
}