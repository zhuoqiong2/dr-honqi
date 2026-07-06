package com.dr.driver.service.service;

import com.dr.driver.common.common.dto.response.app.AchievementDataResponse;
import com.dr.driver.service.entity.AchievementConfig;

import java.util.List;

/**
 * 成就数据服务 - 为前端提供用户实际数据用于计算成就进度
 */
public interface AchievementDataService {

    /**
     * 获取用户的成就数据（包含用户实际数据，供前端计算进度）
     * @param driverId 司机ID
     * @return 成就数据列表
     */
    List<AchievementDataResponse> getAchievementData(Long driverId);

    /**
     * 获取用户单个成就的详细数据
     * @param driverId 司机ID
     * @param achievementCode 成就代码
     * @return 成就数据
     */
    AchievementDataResponse getAchievementDataByCode(Long driverId, String achievementCode);

    /**
     * 检查用户是否满足成就领取条件（后端二次校验）
     * @param driverId 司机ID
     * @param achievementCode 成就代码
     * @return 是否可以领取
     */
    boolean canClaimAchievement(Long driverId, String achievementCode);
}
