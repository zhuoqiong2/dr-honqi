package com.dr.driver.service.dto;

import java.math.BigDecimal;
import lombok.Data;

/**
 * 评估数据类
 * 用于封装司机评估所需的各种数据
 */
@Data
public class EvaluationData {
    private Long actualMileage; // 实际累计里程(km)
    private BigDecimal actualPosAmount; // 实际累计POS交易金额(HKD)
    private Integer actualQualityScore; // 实际素质评分
    private Integer actualMonthlyShifts; // 实际月活跃更数

    public EvaluationData() {
    }

    public EvaluationData(Long actualMileage, BigDecimal actualPosAmount, Integer actualQualityScore, Integer actualMonthlyShifts) {
        this.actualMileage = actualMileage;
        this.actualPosAmount = actualPosAmount;
        this.actualQualityScore = actualQualityScore;
        this.actualMonthlyShifts = actualMonthlyShifts;
    }

}
