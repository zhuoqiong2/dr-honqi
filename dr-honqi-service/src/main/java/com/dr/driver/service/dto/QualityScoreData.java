package com.dr.driver.service.dto;

import lombok.Data;

/**
 * 质素评分数据类
 * 用于封装质素评分所需的各种数据
 */
@Data
public class QualityScoreData {
    // 安全驾驶维度数据
    private long continuousSafeMileage; // 连续安全驾驶里程(km)，用于展示
    private long dailyMileage; // 当天里程(km)，用于评分加分计算
    private int violationDeduction; // 违规扣分总和
    private Integer baseSafeDrivingScore; // 安全驾驶基础分

    // 车厢环境维度数据
    private int complianceBonus; // 合规奖励分
    private int carEnvironmentViolationDeduction; // 车厢环境违规扣分总和
    private Integer baseCarEnvironmentScore; // 车厢环境基础分

    // 换电站使用维度数据
    private int powerStationBonus; // 换电奖励分总和
    private int batterySwapCount; // 月换电次数（用于加分限制计算）
    private boolean zeroCharging; // 是否零充电（纯换电模式）
    private Integer basePowerStationScore; // 换电站使用基础分

    // 出勤活跃度维度数据
    private int monthlyShifts; // 月活跃班数(天)
    private int fullAttendanceStandard; // 全勤标准
    private int continuousAttendanceDays; // 连续出勤天数
    private int attendanceActivityScore; // 出勤加分
    private Integer baseAttendanceScore; // 出勤活跃度基础分

    public QualityScoreData() {
    }

    public QualityScoreData(
            long continuousSafeMileage, int violationDeduction,
            int complianceBonus, int carEnvironmentViolationDeduction,
            int powerStationBonus,
            int monthlyShifts, int fullAttendanceStandard, int continuousAttendanceDays) {
        this.continuousSafeMileage = continuousSafeMileage;
        this.violationDeduction = violationDeduction;
        this.complianceBonus = complianceBonus;
        this.carEnvironmentViolationDeduction = carEnvironmentViolationDeduction;
        this.powerStationBonus = powerStationBonus;
        this.monthlyShifts = monthlyShifts;
        this.fullAttendanceStandard = fullAttendanceStandard;
        this.continuousAttendanceDays = continuousAttendanceDays;
    }

}
