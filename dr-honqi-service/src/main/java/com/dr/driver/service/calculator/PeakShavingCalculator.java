package com.dr.driver.service.calculator;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 离峰换电策略效益计算器
 * 封装离峰换电策略效益计算核心公式
 */
public class PeakShavingCalculator {

    // 默认常量定义
    public static final BigDecimal DEFAULT_POWER_STATION_WEIGHT = new BigDecimal("0.25"); // 默认换电站使用权重
    public static final BigDecimal DEFAULT_MIN_RWB_IMPROVEMENT_RATE = new BigDecimal("0.005"); // 默认最小RWB提升比例(0.5%)
    public static final BigDecimal DEFAULT_MAX_RWB_IMPROVEMENT_RATE = new BigDecimal("0.007"); // 默认最大RWB提升比例(0.7%)
    public static final int DEFAULT_MONTHS_PER_YEAR = 12; // 默认每年月数

    /**
     * 计算换电站使用得分差异
     * 换电站得分差异 = 离峰策略得分 - 一般习惯得分
     */
    public static int calculatePowerStationScoreDiff(int peakShavingScore, int normalScore) {
        return peakShavingScore - normalScore;
    }

    /**
     * 计算总评分差异
     * 总评分差异 = 换电站得分差异 × 换电站使用权重
     */
    public static BigDecimal calculateTotalScoreDiff(int powerStationScoreDiff, BigDecimal powerStationWeight) {
        // 使用传入的配置，如果为null则使用默认值
        BigDecimal weight = (powerStationWeight != null && powerStationWeight.compareTo(BigDecimal.ZERO) > 0) ? powerStationWeight : DEFAULT_POWER_STATION_WEIGHT;
        return BigDecimal.valueOf(powerStationScoreDiff).multiply(weight);
    }

    /**
     * 计算年度总评分提升
     * 年度总评分提升 = 月总评分差异 × 每年月数
     */
    public static BigDecimal calculateAnnualTotalScoreImprovement(BigDecimal monthlyTotalScoreDiff, int monthsPerYear) {
        // 使用传入的配置，如果为null则使用默认值
        int months = (monthsPerYear > 0) ? monthsPerYear : DEFAULT_MONTHS_PER_YEAR;
        return monthlyTotalScoreDiff.multiply(BigDecimal.valueOf(months));
    }

    /**
     * 计算年度RWB产出差异比例
     * 年度RWB产出差异比例 = 年度总评分提升 × 0.5%~0.7%
     */
    public static BigDecimal calculateAnnualRwbImprovementRate(BigDecimal annualTotalScoreImprovement, BigDecimal minRwbImprovementRate, BigDecimal maxRwbImprovementRate) {
        // 使用传入的配置，如果为null则使用默认值
        BigDecimal minRate = (minRwbImprovementRate != null && minRwbImprovementRate.compareTo(BigDecimal.ZERO) > 0) ? minRwbImprovementRate : DEFAULT_MIN_RWB_IMPROVEMENT_RATE;
        BigDecimal maxRate = (maxRwbImprovementRate != null && maxRwbImprovementRate.compareTo(BigDecimal.ZERO) > 0) ? maxRwbImprovementRate : DEFAULT_MAX_RWB_IMPROVEMENT_RATE;
        
        // 计算年度RWB产出差异比例
        BigDecimal rate = annualTotalScoreImprovement.multiply(minRate);
        // 确保比例在合理范围内
        BigDecimal maxRateValue = annualTotalScoreImprovement.multiply(maxRate);
        return rate.compareTo(maxRateValue) > 0 ? maxRateValue : rate;
    }

    /**
     * 计算年度RWB产出差异
     * 年度RWB产出差异 = 年度基础RWB产出 × 年度RWB产出差异比例
     */
    public static int calculateAnnualRwbDiff(int annualBaseRwbOutput, BigDecimal annualRwbImprovementRate) {
        return BigDecimal.valueOf(annualBaseRwbOutput).multiply(annualRwbImprovementRate).setScale(0, RoundingMode.HALF_UP).intValue();
    }

}
