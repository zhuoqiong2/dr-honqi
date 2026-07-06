package com.dr.driver.service.service.impl;

import com.dr.driver.service.calculator.AchievementCalculator;
import com.dr.driver.service.dto.AchievementCalculationData;
import com.dr.driver.service.dto.AchievementCalculationResult;
import com.dr.driver.service.service.AchievementService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 成就系统年度收益计算服务实现
 * 封装成就系统年度收益计算核心公式
 */
@Slf4j
@Service
public class AchievementServiceImpl implements AchievementService {

    @Override
    public AchievementCalculationResult calculateAnnualAchievementBenefit(AchievementCalculationData calculationData) {
        try {
            // 计算年度成就总奖励RWB
            int annualAchievementReward = AchievementCalculator.calculateAnnualAchievementReward(
                    calculationData.getAchievementRewards());

            // 计算成就奖励占比
            double achievementRewardRatio = AchievementCalculator.calculateAchievementRewardRatio(
                    annualAchievementReward,
                    calculationData.getAnnualBaseRwbOutput());

            // 创建并返回结果
            AchievementCalculationResult result = new AchievementCalculationResult();
            result.setAnnualAchievementReward(annualAchievementReward);
            result.setAchievementRewardRatio(achievementRewardRatio);

            return result;
        } catch (Exception e) {
            log.error("计算成就系统年度收益失败", e);
            throw e;
        }
    }

}
