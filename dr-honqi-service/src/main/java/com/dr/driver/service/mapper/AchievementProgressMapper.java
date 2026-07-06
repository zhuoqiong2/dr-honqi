package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.AchievementProgress;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface AchievementProgressMapper extends BaseMapper<AchievementProgress> {

    /**
     * 获取用户的成就进度
     */
    List<AchievementProgress> getByUserId(Long userId);

    /**
     * 获取用户指定成就的进度
     */
    AchievementProgress getByUserIdAndCode(Long userId, String achievementCode);
}
