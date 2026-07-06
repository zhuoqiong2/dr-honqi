package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.entity.DriverQualityCoefficientConfig;
import com.dr.driver.service.mapper.DriverQualityCoefficientConfigMapper;
import com.dr.driver.service.service.DriverQualityCoefficientConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * 质素系数配置Service实现
 */
@Slf4j
@Service
public class DriverQualityCoefficientConfigServiceImpl
        extends ServiceImpl<DriverQualityCoefficientConfigMapper, DriverQualityCoefficientConfig>
        implements DriverQualityCoefficientConfigService {

    @Override
    public DriverQualityCoefficientConfig getByScore(BigDecimal compositeScore) {
        if (compositeScore == null) {
            return null;
        }
        try {
            // 查询评分范围内的配置: minScore <= score <= maxScore
            // 例如 totalScore=92, 需要找 minScore=90, maxScore=100 的配置
            return this.lambdaQuery()
                    .le(DriverQualityCoefficientConfig::getMinScore, compositeScore)
                    .ge(DriverQualityCoefficientConfig::getMaxScore, compositeScore)
                    .eq(DriverQualityCoefficientConfig::getIsActive, 1)
                    .one();
        } catch (Exception e) {
            log.error("根据评分 {} 获取质素系数配置失败: {}", compositeScore, e.getMessage(), e);
            return null;
        }
    }

    @Override
    public List<DriverQualityCoefficientConfig> getAllActive() {
        return this.lambdaQuery()
                .eq(DriverQualityCoefficientConfig::getIsActive, 1)
                .orderByDesc(DriverQualityCoefficientConfig::getMinScore)
                .list();
    }
}
