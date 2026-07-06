package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.DriverCumulativeData;

import java.math.BigDecimal;

/**
 * 司机累计数据服务接口
 */
public interface DriverCumulativeDataService extends IService<DriverCumulativeData> {

    /**
     * 根据司机ID获取累计数据
     * @param driverId 司机ID
     * @return 累计数据
     */
    DriverCumulativeData getByDriverId(Long driverId);

    /**
     * 累加当日数据到累计表
     * @param driverId 司机ID
     * @param dayMileage 当日里程
     * @param dayPosAmount 当日POS金额
     * @param daySwapCount 当日换电次数
     * @param dayChargeCount 当日充电次数
     * @param hasWorkDay 是否有出勤
     */
    void addDailyData(Long driverId, BigDecimal dayMileage, BigDecimal dayPosAmount, Integer daySwapCount, Integer dayChargeCount, boolean hasWorkDay);

    /**
     * 初始化或同步累计数据
     * 从driver_user表同步mileage_total到累计表
     * @param driverId 司机ID
     * @param mileageTotal 从driver_user表同步的累计里程
     */
    void initOrSyncFromDriverUser(Long driverId, BigDecimal mileageTotal);

    /**
     * 获取月度统计数据
     * 如果是新月第一天，重置月度统计
     * @param driverId 司机ID
     * @return 月度统计数据 [本月换电次数, 本月出勤天数]
     */
    int[] getMonthlyStats(Long driverId);

}