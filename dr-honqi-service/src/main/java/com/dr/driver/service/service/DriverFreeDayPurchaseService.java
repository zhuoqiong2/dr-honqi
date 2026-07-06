package com.dr.driver.service.service;

import java.math.BigDecimal;

/**
 * 用户免租购买Service
 */
public interface DriverFreeDayPurchaseService {

    /**
     * 购买免租
     * @param driverId 司机ID
     * @param dayLevel 购买的等级（1-6）
     * @return 是否购买成功
     */
    boolean purchaseFreeDay(Long driverId, Integer dayLevel);

    /**
     * 检查是否可以购买指定等级
     * @param driverId 司机ID
     * @param dayLevel 要购买的等级
     * @return 错误信息，如果可以购买返回null
     */
    String checkCanPurchase(Long driverId, Integer dayLevel);

    /**
     * 获取用户当前可用的免租天数
     * @param driverId 司机ID
     * @return 可用的免租天数
     */
    int getAvailableFreeDays(Long driverId);

    /**
     * 扣除免租天数（使用免租）
     * @param driverId 司机ID
     * @param days 使用的天数
     */
    void deductFreeDays(Long driverId, Integer days);
}