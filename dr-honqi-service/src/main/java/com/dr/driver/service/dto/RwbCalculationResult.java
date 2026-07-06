package com.dr.driver.service.dto;

import lombok.Data;

/**
 * RWB计算结果类
 * 用于封装RWB产出计算的各种结果
 */
@Data
public class RwbCalculationResult {
    // 各部分RWB产出
    private int mileageMiningRwb; // 里程挖矿RWB
    private int posMiningRwb; // POS交易挖矿RWB
    private int batterySwapRewardRwb; // 换电站奖励RWB
    
    // 总产出
    private int totalOutputRwb; // 当月总产出RWB
    
    // 成就奖励
    private int achievementRewardRwb; // 当月成就总奖励RWB
    
    // 总收益
    private int totalIncomeRwb; // 当月总收益RWB
}
