package com.dr.driver.service.service;

import com.dr.driver.service.dto.AchievementCalculationData;
import com.dr.driver.service.dto.AchievementCalculationResult;

/**
 * 成就系统年度收益计算服务接口
 * 封装成就系统年度收益计算核心公式
 */
public interface AchievementService {

    /**
     * 计算成就系统年度收益
     * 包含年度成就总奖励和成就奖励占比的全量计算
     * @param calculationData 成就系统年度收益计算数据
     * @return 成就系统年度收益计算结果
     */
    AchievementCalculationResult calculateAnnualAchievementBenefit(AchievementCalculationData calculationData);

}
