package com.dr.driver.service.calculator;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 降级影响计算器
 * 封装事故对评分与RWB影响计算核心公式
 */
public class AccidentImpactCalculator {

    // 常量定义
    public static final BigDecimal SAFE_DRIVING_WEIGHT = new BigDecimal("0.4"); // 安全驾驶权重

    /**
     * 计算事故对总评分的影响
     * 事故对总评分影响 = -事故扣分 × 安全驾驶权重(40%)
     */
    public static BigDecimal calculateAccidentImpactOnScore(int accidentDeduction) {
        return BigDecimal.valueOf(-accidentDeduction).multiply(SAFE_DRIVING_WEIGHT);
    }

    /**
     * 计算调整后总评分
     * 调整后总评分 = 原预估总评分 + 事故对总评分影响
     */
    public static BigDecimal calculateAdjustedTotalScore(BigDecimal originalEstimatedScore, BigDecimal accidentImpactOnScore) {
        return originalEstimatedScore.add(accidentImpactOnScore);
    }

    /**
     * 计算RWB产出差异
     * RWB产出差异 = 事故后预估RWB - 无事故预估RWB
     */
    public static int calculateRwbOutputDiff(int estimatedRwbAfterAccident, int estimatedRwbWithoutAccident) {
        return estimatedRwbAfterAccident - estimatedRwbWithoutAccident;
    }

    /**
     * 计算RWB产出下降比例
     * RWB产出下降比例 = (RWB产出差异 / 无事故预估RWB) × 100%
     */
    public static BigDecimal calculateRwbOutputDeclineRatio(int rwbOutputDiff, int estimatedRwbWithoutAccident) {
        if (estimatedRwbWithoutAccident == 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal ratio = BigDecimal.valueOf(rwbOutputDiff).multiply(new BigDecimal("100")).divide(BigDecimal.valueOf(estimatedRwbWithoutAccident), 1, RoundingMode.HALF_UP);
        return ratio;
    }

}
