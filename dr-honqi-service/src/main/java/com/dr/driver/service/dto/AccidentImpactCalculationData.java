package com.dr.driver.service.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 降级影响计算数据类
 * 用于封装降级影响计算所需的各种数据
 */
@Data
public class AccidentImpactCalculationData {
    // 事故相关数据
    private int accidentDeduction; // 事故扣分
    
    // 评分相关数据
    private BigDecimal originalEstimatedScore; // 原预估总评分
    
    // RWB产出相关数据
    private int estimatedRwbAfterAccident; // 事故后预估RWB
    private int estimatedRwbWithoutAccident; // 无事故预估RWB
}
