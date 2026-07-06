package com.dr.driver.service.service;

import com.dr.driver.service.entity.DriverFreeDayConfig;

import java.util.List;

/**
 * 免租兑换配置Service
 */
public interface DriverFreeDayConfigService {

    /**
     * 获取所有启用的配置
     */
    List<DriverFreeDayConfig> getActiveConfigs();

    /**
     * 根据等级获取配置
     */
    DriverFreeDayConfig getByLevel(Integer dayLevel);
}