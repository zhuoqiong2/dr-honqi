package com.dr.driver.service.service;

import com.dr.driver.service.entity.DriverRwbDaily;

import java.math.BigDecimal;

/**
 * 成就RWB奖励服务
 */
public interface AchievementRewardService {

    /**
     * 发放成就RWB奖励
     * @param driverId 司机ID
     * @param achievementCode 成就代码
     * @param rwbReward RWB奖励数量
     * @return 是否发放成功
     */
    boolean grantAchievementReward(Long driverId, String achievementCode, Integer rwbReward);

    /**
     * 获取用户当前RWB余额
     * @param driverId 司机ID
     * @return RWB余额
     */
    BigDecimal getRwbBalance(Long driverId);
}
