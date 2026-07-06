package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.DriverQualityScoreBonusConfig;

import java.util.List;

/**
 * 素质评分加分配置 Service
 */
public interface DriverQualityScoreBonusConfigService extends IService<DriverQualityScoreBonusConfig> {

    /**
     * 根据维度名称获取加分配置
     */
    List<DriverQualityScoreBonusConfig> getByDimensionName(String dimensionName);

    /**
     * 获取所有启用的加分配置
     */
    List<DriverQualityScoreBonusConfig> getActiveConfigs();

    /**
     * 计算加分（应用限制）
     * @param dimensionName 维度名称
     * @param conditionValue 条件值（如连续天数、月出勤次数等）
     * @return 实际加分值
     */
    int calculateBonusScore(String dimensionName, Object conditionValue);
}
