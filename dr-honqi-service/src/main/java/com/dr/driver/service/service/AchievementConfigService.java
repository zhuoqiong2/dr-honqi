package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.AchievementConfig;

import java.util.List;

/**
 * 成就配置服务
 */
public interface AchievementConfigService extends IService<AchievementConfig> {

    /**
     * 获取所有启用的成就配置
     */
    List<AchievementConfig> getAllActiveAchievements();

    /**
     * 根据分类获取成就配置
     * @param category 分类（1-换电站 2-换电忠诚 3-里程 4-数码先锋）
     */
    List<AchievementConfig> getAchievementsByCategory(Integer category);

    /**
     * 获取成就配置详情
     */
    AchievementConfig getByCode(String achievementCode);
}
