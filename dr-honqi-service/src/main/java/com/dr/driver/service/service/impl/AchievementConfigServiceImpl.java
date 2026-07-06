package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.entity.AchievementConfig;
import com.dr.driver.service.mapper.AchievementConfigMapper;
import com.dr.driver.service.service.AchievementConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AchievementConfigServiceImpl extends ServiceImpl<AchievementConfigMapper, AchievementConfig> implements AchievementConfigService {

    @Override
    public List<AchievementConfig> getAllActiveAchievements() {
        try {
            LambdaQueryWrapper<AchievementConfig> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(AchievementConfig::getIsActive, 1);
            wrapper.orderByAsc(AchievementConfig::getCategory);
            wrapper.orderByAsc(AchievementConfig::getTargetValue);
            List<AchievementConfig> list = this.list(wrapper);
            log.info("获取所有启用成就配置成功，数量: {}", list.size());
            return list;
        } catch (Exception e) {
            log.error("获取所有启用成就配置失败: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<AchievementConfig> getAchievementsByCategory(Integer category) {
        try {
            LambdaQueryWrapper<AchievementConfig> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(AchievementConfig::getCategory, category);
            wrapper.eq(AchievementConfig::getIsActive, 1);
            wrapper.orderByAsc(AchievementConfig::getTargetValue);
            List<AchievementConfig> list = this.list(wrapper);
            log.info("获取成就配置成功，分类: {}, 数量: {}", category, list.size());
            return list;
        } catch (Exception e) {
            log.error("获取成就配置失败，分类: {}, 错误: {}", category, e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    @Override
    public AchievementConfig getByCode(String achievementCode) {
        try {
            LambdaQueryWrapper<AchievementConfig> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(AchievementConfig::getAchievementCode, achievementCode);
            return this.getOne(wrapper);
        } catch (Exception e) {
            log.error("获取成就配置失败，代码: {}, 错误: {}", achievementCode, e.getMessage(), e);
            return null;
        }
    }
}
