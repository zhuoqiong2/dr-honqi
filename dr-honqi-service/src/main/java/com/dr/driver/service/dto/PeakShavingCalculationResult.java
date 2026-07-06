package com.dr.driver.service.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 离峰换电策略效益计算结果类
 * 用于封装离峰换电策略效益计算的各种结果
 */
@Data
public class PeakShavingCalculationResult {
    // 月度评分差异
    private int powerStationScoreDiff; // 换电站得分差异
    private BigDecimal monthlyTotalScoreDiff; // 月总评分差异
    
    // 年度效益差异
    private BigDecimal annualTotalScoreImprovement; // 年度总评分提升
    private BigDecimal annualRwbImprovementRate; // 年度RWB产出差异比例
    private int annualRwbDiff; // 年度RWB产出差异
}
