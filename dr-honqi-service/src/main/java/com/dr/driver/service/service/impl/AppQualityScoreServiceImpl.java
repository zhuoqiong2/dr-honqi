package com.dr.driver.service.service.impl;

import com.dr.driver.service.dto.QualityScoreConfigDTO;
import com.dr.driver.service.entity.DriverQualityScoreConfig;
import com.dr.driver.service.entity.DriverQualityScoreBonusConfig;
import com.dr.driver.service.service.AppQualityScoreService;
import com.dr.driver.service.service.DriverQualityScoreConfigService;
import com.dr.driver.service.service.DriverQualityScoreBonusConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 质素评分 App 端服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppQualityScoreServiceImpl implements AppQualityScoreService {

    private final DriverQualityScoreConfigService driverQualityScoreConfigService;
    private final DriverQualityScoreBonusConfigService driverQualityScoreBonusConfigService;

    @Override
    public List<DriverQualityScoreConfig> getActiveDimensions() {
        List<DriverQualityScoreConfig> dimensions = driverQualityScoreConfigService.lambdaQuery()
                .eq(DriverQualityScoreConfig::getIsActive, 1)
                .list();
        log.debug("获取启用的评分维度列表，共{}个维度", dimensions.size());
        return dimensions;
    }

    @Override
    public List<QualityScoreConfigDTO> getAllActiveConfigs() {
        List<DriverQualityScoreConfig> dimensions = driverQualityScoreConfigService.lambdaQuery()
                .eq(DriverQualityScoreConfig::getIsActive, 1)
                .list();

        List<QualityScoreConfigDTO> result = new ArrayList<>();
        for (DriverQualityScoreConfig dimension : dimensions) {
            QualityScoreConfigDTO dto = new QualityScoreConfigDTO();
            dto.setId(dimension.getId());
            dto.setDimensionName(dimension.getDimensionName());
            dto.setBaseScore(dimension.getBaseScore());
            dto.setDimensionWeight(dimension.getDimensionWeight());
            dto.setIsDeductible(dimension.getIsDeductible());
            dto.setEffectiveStartTime(dimension.getEffectiveStartTime());
            dto.setEffectiveEndTime(dimension.getEffectiveEndTime());
            dto.setIsActive(dimension.getIsActive());
            result.add(dto);
        }

        log.debug("获取所有启用的评分配置，共{}个维度", result.size());
        return result;
    }

    @Override
    public List<DriverQualityScoreBonusConfig> getActiveBonusConfigs() {
        List<DriverQualityScoreBonusConfig> bonusConfigs = driverQualityScoreBonusConfigService.lambdaQuery()
                .eq(DriverQualityScoreBonusConfig::getIsActive, 1)
                .list();
        log.debug("获取启用的加分配置列表，共{}个配置", bonusConfigs.size());
        return bonusConfigs;
    }

    @Override
    public Map<String, List<DriverQualityScoreBonusConfig>> getActiveBonusConfigsGrouped() {
        List<DriverQualityScoreBonusConfig> bonusConfigs = driverQualityScoreBonusConfigService.lambdaQuery()
                .eq(DriverQualityScoreBonusConfig::getIsActive, 1)
                .list();

        // 按dimensionName分组
        Map<String, List<DriverQualityScoreBonusConfig>> grouped = bonusConfigs.stream()
                .collect(Collectors.groupingBy(c -> c.getDimensionName() != null ? c.getDimensionName() : "未分类"));

        log.debug("获取启用的加分配置列表（按维度���组），共{}个维度", grouped.size());
        return grouped;
    }

}