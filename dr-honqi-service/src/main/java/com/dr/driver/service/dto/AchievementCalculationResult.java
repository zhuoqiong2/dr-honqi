package com.dr.driver.service.dto;

import lombok.Data;

/**
 * 成就系统年度收益计算结果类
 * 用于封装成就系统年度收益计算的各种结果
 */
@Data
public class AchievementCalculationResult {
    // 年度成就总奖励RWB
    private int annualAchievementReward;
    
    // 成就奖励占比
    private double achievementRewardRatio;
}
