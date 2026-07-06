package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.DriverMonthlyStats;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 司机月度统计 Mapper
 */
public interface DriverMonthlyStatsMapper extends BaseMapper<DriverMonthlyStats> {

    /**
     * 获取司机指定月份的数据
     */
    DriverMonthlyStats getByDriverIdAndMonth(Long driverId, String statisticsMonth);

    /**
     * 获取多个司机的指定月份数据
     */
    List<DriverMonthlyStats> listByDriverIdsAndMonth(List<Long> driverIds, String statisticsMonth);

    /**
     * 原子累加月度统计数据（包含创建记录）
     * 使用 INSERT ... ON DUPLICATE KEY UPDATE 避免并发问题
     */
    int atomicAddMonthlyData(@Param("driverId") Long driverId,
                             @Param("month") String month,
                             @Param("dayMileage") BigDecimal dayMileage,
                             @Param("dayPosAmount") BigDecimal dayPosAmount,
                             @Param("daySwapCount") Integer daySwapCount,
                             @Param("hasWorkDay") boolean hasWorkDay);

}