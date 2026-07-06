package com.dr.driver.service.dto;

import lombok.Data;

/**
 * 月度质素评分数据类
 */
@Data
public class MonthlyQualityScoreData {
    // 安全驾驶维度数据
    private long dailyMileage; // 月度总里程(km)
    private long continuousSafeMileage; // 连续安全驾驶里程(km)
    private long violationMileage; // 有违规的订单里程(km)
    private int violationDeduction; // 违规扣分总和
    private int violationCount; // 违规次数

    // 车厢环境维度数据
    private int complianceBonus; // 合规奖励分
    private int carEnvironmentViolationDeduction; // 车厢环境违规扣分总和

    // 换电站使用维度数据
    private int powerStationBonus; // 换电奖励分总和
    private int batterySwapCount; // 月换电次数
    private int chargeCount; // 月充电次数
    private boolean zeroCharging; // 是否零充电（纯换电模式）

    // 出勤活跃度维度数据
    private int monthlyShifts; // 月出勤天数
    private int fullAttendanceStandard; // 全勤标准
    private int continuousAttendanceDays; // 连续出勤天数
    private int attendanceActivityScore; // 出勤加分
}