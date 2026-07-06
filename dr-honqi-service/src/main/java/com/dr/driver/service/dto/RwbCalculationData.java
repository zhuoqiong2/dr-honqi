package com.dr.driver.service.dto;

import lombok.Data;
import java.math.BigDecimal;

/**
 * RWB计算数据类
 * 用于封装RWB产出计算所需的各种数据
 */
@Data
public class RwbCalculationData {
    // 规则ID，用于从数据库获取配置
    private Integer ruleId;
    
    // 基础数据
    private BigDecimal totalMileage; // 当月总行驶里程(km)
    private BigDecimal totalPosAmount; // 当月POS交易总额(HKD)
    private int batterySwapCount; // 当月换电次数
    
    // 倍率数据
    private BigDecimal levelMultiplier; // 等级倍率
    private BigDecimal qualityCoefficient; // 质素系数
    
    // 成就奖励数据
    private int[] achievementRewards; // 所有解锁成就奖励RWB数组
}
