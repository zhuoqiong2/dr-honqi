package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.DriverLevelConfig;

import java.math.BigDecimal;
import java.util.List;

/**
 * 司机等级配置Service
 */
public interface DriverLevelConfigService extends IService<DriverLevelConfig> {

    /**
     * 根据等级获取配置
     */
    DriverLevelConfig getByLevel(Integer level);

    /**
     * 获取所有启用的等级配置
     */
    List<DriverLevelConfig> getAllActiveLevels();

    /**
     * 根据里程和POS交易判断可晋升的等级
     */
    DriverLevelConfig getNextLevel(Integer currentLevel, Integer totalMileage, BigDecimal totalPosAmount);

    /**
     * 根据里程、POS交易、质素评分、月活跃班数判断可晋升的等级
     */
    DriverLevelConfig getNextLevel(Integer currentLevel, Integer totalMileage, BigDecimal totalPosAmount,
                                    Integer avgQualityScore, Integer monthlyShifts);
}
