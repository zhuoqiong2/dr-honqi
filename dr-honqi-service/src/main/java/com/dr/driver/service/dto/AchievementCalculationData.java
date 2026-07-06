package com.dr.driver.service.dto;

import lombok.Data;

/**
 * 成就系统年度收益计算数据类
 * 用于封装成就系统年度收益计算所需的各种数据
 */
@Data
public class AchievementCalculationData {
    // 当年所有解锁成就奖励RWB数组
    private int[] achievementRewards;
    
    // 年度基础RWB产出
    private int annualBaseRwbOutput;
}
