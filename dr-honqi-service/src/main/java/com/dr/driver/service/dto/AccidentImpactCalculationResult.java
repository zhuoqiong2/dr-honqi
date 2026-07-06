package com.dr.driver.service.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 降级影响计算结果类
 * 用于封装降级影响计算的各种结果
 */
@Data
public class AccidentImpactCalculationResult {
    // 事故对评分的影响
    private BigDecimal accidentImpactOnScore; // 事故对总评分影响
    private BigDecimal adjustedTotalScore; // 调整后总评分
    
    // 事故对RWB产出的影响
    private int rwbOutputDiff; // RWB产出差异
    private BigDecimal rwbOutputDeclineRatio; // RWB产出下降比例
}
