package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.DriverQualityCoefficientConfig;

import java.math.BigDecimal;
import java.util.List;

/**
 * 质素系数配置Service
 */
public interface DriverQualityCoefficientConfigService extends IService<DriverQualityCoefficientConfig> {

    /**
     * 根据综合评分获取对应的质素系数配置
     */
    DriverQualityCoefficientConfig getByScore(BigDecimal compositeScore);

    /**
     * 获取所有启用的质素系数配置
     */
    List<DriverQualityCoefficientConfig> getAllActive();
}
