package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.DriverMonthlyStats;

/**
 * 司机月度统计服务接口
 */
public interface DriverMonthlyStatsService extends IService<DriverMonthlyStats> {

    /**
     * 获取或创建当月统计记录
     * @param driverId 司机ID
     * @return 月度统计
     */
    DriverMonthlyStats getOrCreateCurrentMonth(Long driverId);

    /**
     * 获取指定月份的统计
     * @param driverId 司机ID
     * @param month 统计月份YYYYMM
     * @return 月度统计
     */
    DriverMonthlyStats getByDriverIdAndMonth(Long driverId, String month);

    /**
     * 累加指定日期的统计数据
     * 根据calculateDate确定月份，写入对应月份的统计记录
     * @param driverId 司机ID
     * @param calculateDate 计算日期
     * @param dayMileage 当日里程
     * @param dayPosAmount 当日POS
     * @param daySwapCount 当日换电次数
     * @param hasWorkDay 是否有出勤
     */
    void addMonthlyData(Long driverId, java.time.LocalDate calculateDate, java.math.BigDecimal dayMileage, java.math.BigDecimal dayPosAmount, Integer daySwapCount, boolean hasWorkDay);

    /**
     * 累加当月统计数据（默认使用当前月份）
     * @param driverId 司机ID
     * @param dayMileage 当日里程
     * @param dayPosAmount 当日POS
     * @param daySwapCount 当日换电次数
     * @param hasWorkDay 是否有出勤
     */
    void addMonthlyData(Long driverId, java.math.BigDecimal dayMileage, java.math.BigDecimal dayPosAmount, Integer daySwapCount, boolean hasWorkDay);

    /**
     * 获取上个月未换算的加分
     * @param driverId 司机ID
     * @return [换电加分, 出勤加分]
     */
    int[] getLastMonthUnconvertedBonus(Long driverId);

    /**
     * 标记为已换算
     * @param driverId 司机ID
     */
    void markAsConverted(Long driverId);

}