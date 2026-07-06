package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.AchievementConfig;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface AchievementConfigMapper extends BaseMapper<AchievementConfig> {

    /**
     * 获取所有启用的成就配置
     */
    List<AchievementConfig> getAllActive();

    /**
     * 根据分类获取成就配置
     */
    List<AchievementConfig> getByCategory(String category);
}
