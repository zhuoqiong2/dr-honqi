package com.dr.driver.service.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 月度质素评分结果类
 */
@Data
public class MonthlyQualityScoreResult {
    private int safeDrivingScore; // 安全驾驶评分
    private int carEnvironmentScore; // 车厢环境评分
    private int powerStationScore; // 换电站使用评分
    private int attendanceActivityScore; // 出勤活跃度评分
    private BigDecimal totalQualityScore; // 总分
    private BigDecimal qualityCoefficient; // 质素系数

    public MonthlyQualityScoreResult(int safeDrivingScore, int carEnvironmentScore, int powerStationScore,
                                      int attendanceActivityScore, BigDecimal totalQualityScore, BigDecimal qualityCoefficient) {
        this.safeDrivingScore = safeDrivingScore;
        this.carEnvironmentScore = carEnvironmentScore;
        this.powerStationScore = powerStationScore;
        this.attendanceActivityScore = attendanceActivityScore;
        this.totalQualityScore = totalQualityScore;
        this.qualityCoefficient = qualityCoefficient;
    }
}