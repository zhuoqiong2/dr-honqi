package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.AchievementProgress;

import java.util.List;

/**
 * 成就进度服务
 */
public interface AchievementProgressService extends IService<AchievementProgress> {

    /**
     * 获取用户的成就进度列表
     * @param driverId 司机ID
     * @return 成就进度列表
     */
    List<AchievementProgress> getByDriverId(Long driverId);

    /**
     * 获取用户指定成就的进度
     * @param driverId 司机ID
     * @param achievementCode 成就代码
     * @return 成就进度
     */
    AchievementProgress getByDriverIdAndCode(Long driverId, String achievementCode);

    /**
     * 更新成就进度
     * @param driverId 司机ID
     * @param achievementCode 成就代码
     * @param currentValue 当前进度值
     * @return 是否更新成功
     */
    boolean updateProgress(Long driverId, String achievementCode, Integer currentValue);

    /**
     * 标记成就为已完成
     * @param driverId 司机ID
     * @param achievementCode 成就代码
     * @return 是否标记成功
     */
    boolean markAsCompleted(Long driverId, String achievementCode);

    /**
     * 标记成就为已领取奖励
     * @param driverId 司机ID
     * @param achievementCode 成就代码
     * @return 是否标记成功
     */
    boolean markAsClaimed(Long driverId, String achievementCode);

    /**
     * 获取用户已完成的成就列表
     * @param driverId 司机ID
     * @return 已完成的成就列表
     */
    List<AchievementProgress> getCompletedAchievements(Long driverId);

    /**
     * 获取用户可领取奖励的成就列表
     * @param driverId 司机ID
     * @return 已完成但未领取奖励的成就列表
     */
    List<AchievementProgress> getClaimableAchievements(Long driverId);
}
