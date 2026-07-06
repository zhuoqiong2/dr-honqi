package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.DriverRwbDaily;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface DriverRwbDailyMapper extends BaseMapper<DriverRwbDaily> {

    DriverRwbDaily findByDriverIdAndDate(@Param("driverId") Long driverId, @Param("calculateDate") LocalDate calculateDate);

    List<DriverRwbDaily> findByDate(@Param("calculateDate") LocalDate calculateDate);

    Integer sumTotalRwbByDriverId(@Param("driverId") Long driverId);

    /**
     * 获取司机最新计算日期
     * @param driverId 司机ID
     * @return 最新日期，如果没有则返回null
     */
    LocalDate getMaxCalculateDateByDriverId(Long driverId);

    /**
     * 获取司机最早有换电数据的日期
     * @param driverId 司机ID
     * @return 最早日期，如果没有则返回null
     */
    LocalDate getMinCalculateDateByDriverId(Long driverId);

    /**
     * 查询指定日期范围有换电的日期列表
     * @param driverId 司机ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 有换电的日期列表
     */
    List<LocalDate> findSwapDatesByDriverIdAndDateRange(@Param("driverId") Long driverId,
                                                    @Param("startDate") LocalDate startDate,
                                                    @Param("endDate") LocalDate endDate);
}
