package com.dr.driver.service.service;

import com.dr.driver.service.entity.DriverFreeDayConfig;
import com.dr.driver.service.entity.DriverFreeDayPurchase;

import java.util.List;

/**
 * 免租兑换Service
 */
public interface DriverFreeDayService {

    /**
     * 获取启用的配置列表
     */
    List<DriverFreeDayConfig> getActiveConfigs();

    /**
     * 根据等级获取配置
     */
    DriverFreeDayConfig getConfigByLevel(Integer dayLevel);

    /**
     * 根据ID获取配置
     */
    DriverFreeDayConfig getConfigById(Long id);

    /**
     * 获取用户当月购买记录
     */
    List<DriverFreeDayPurchase> getPurchasesByDriverIdAndMonth(Long driverId, String purchaseMonth);

    /**
     * 检查用户当月是否已购买该等级
     */
    boolean hasPurchased(Long driverId, String purchaseMonth, Integer dayLevel);

    /**
     * 获取用户可用免租天数
     */
    Integer getAvailableDays(Long driverId);

    /**
     * 购买免租
     */
    void purchaseFreeDay(Long driverId, Integer dayLevel);
}