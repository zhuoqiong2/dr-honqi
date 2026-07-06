package com.dr.driver.service.dto;

import java.math.BigDecimal;
import lombok.Data;

/**
 * 质素评分结果类
 * 用于封装质素评分的各种结果
 */
@Data
public class QualityScoreResult {
    // 各维度得分
    private int safeDrivingScore; // 安全驾驶维度得分
    private int carEnvironmentScore; // 车厢环境维度得分
    private int powerStationScore; // 换电站使用维度得分
    private int attendanceActivityScore; // 出勤活跃度维度得分

    // 总评分
    private BigDecimal totalQualityScore; // 总质素评分

    // 质素系数
    private BigDecimal qualityCoefficient; // 质素系数

    // 调整相关
    private boolean isAdjusted; // 是否为调整后的评分
    private int accidentDeduction; // 事故扣分

    public QualityScoreResult() {
    }

    public QualityScoreResult(
            int safeDrivingScore, int carEnvironmentScore, int powerStationScore, int attendanceActivityScore,
            BigDecimal totalQualityScore, BigDecimal qualityCoefficient) {
        this.safeDrivingScore = safeDrivingScore;
        this.carEnvironmentScore = carEnvironmentScore;
        this.powerStationScore = powerStationScore;
        this.attendanceActivityScore = attendanceActivityScore;
        this.totalQualityScore = totalQualityScore;
        this.qualityCoefficient = qualityCoefficient;
        this.isAdjusted = false;
    }

    public QualityScoreResult(
            int safeDrivingScore, int carEnvironmentScore, int powerStationScore, int attendanceActivityScore,
            BigDecimal totalQualityScore, BigDecimal qualityCoefficient, int accidentDeduction) {
        this.safeDrivingScore = safeDrivingScore;
        this.carEnvironmentScore = carEnvironmentScore;
        this.powerStationScore = powerStationScore;
        this.attendanceActivityScore = attendanceActivityScore;
        this.totalQualityScore = totalQualityScore;
        this.qualityCoefficient = qualityCoefficient;
        this.isAdjusted = true;
        this.accidentDeduction = accidentDeduction;
    }

}
