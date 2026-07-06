package com.dr.driver.service.calculator;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 成就系统年度收益计算器
 * 封装成就系统年度收益计算核心公式
 */
public class AchievementCalculator {

    /**
     * 计算年度成就总奖励RWB
     * 年度成就总奖励RWB = 当年所有解锁成就奖励RWB之和
     */
    public static int calculateAnnualAchievementReward(int[] achievementRewards) {
        if (achievementRewards == null || achievementRewards.length == 0) {
            return 0;
        }
        int totalReward = 0;
        for (int reward : achievementRewards) {
            totalReward += reward;
        }
        return totalReward;
    }

    /**
     * 计算成就奖励占比
     * 成就奖励占比 = (年度成就总奖励RWB / (年度基础RWB产出 + 年度成就总奖励RWB)) × 100%
     */
    public static double calculateAchievementRewardRatio(int annualAchievementReward, int annualBaseRwbOutput) {
        if (annualBaseRwbOutput == 0 && annualAchievementReward == 0) {
            return 0.0;
        }
        double totalRwb = annualBaseRwbOutput + annualAchievementReward;
        double ratio = (annualAchievementReward / totalRwb) * 100.0;
        // 保留两位小数
        return BigDecimal.valueOf(ratio).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

}
