package com.dr.driver.service.service;

import com.dr.driver.service.dto.QualityScoreConfigDTO;
import com.dr.driver.service.entity.DriverQualityScoreConfig;
import com.dr.driver.service.entity.DriverQualityScoreBonusConfig;

import java.util.List;
import java.util.Map;

/**
 * 质素评分 App 端服务接口
 */
public interface AppQualityScoreService {

    /**
     * 获取启用的评分维度列表
     * @return 启用的评分维度列表
     */
    List<DriverQualityScoreConfig> getActiveDimensions();

    /**
     * 获取所有启用的评分配置
     * @return 所有启用的评分配置
     */
    List<QualityScoreConfigDTO> getAllActiveConfigs();

    /**
     * 获取启用的加分配置列表
     * @return 启用的加分配置列表
     */
    List<DriverQualityScoreBonusConfig> getActiveBonusConfigs();

    /**
     * 获取启用的加分配置列表（按维度分组）
     * @return 按维度分组的加分配置 Map<dimensionName, List<DriverQualityScoreBonusConfig>>
     */
    Map<String, List<DriverQualityScoreBonusConfig>> getActiveBonusConfigsGrouped();

}
