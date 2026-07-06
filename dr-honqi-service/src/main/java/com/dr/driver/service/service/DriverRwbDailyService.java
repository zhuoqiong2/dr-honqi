package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.DriverRwbDaily;
import com.dr.driver.service.entity.DriverUser;

import java.time.LocalDate;
import java.util.List;

/**
 * 司机每日RWB产出服务
 */
public interface DriverRwbDailyService extends IService<DriverRwbDaily> {

    /**
     * 计算并保存司机每日RWB产出
     * @param driverId 司机ID
     * @param calculateDate 计算日期
     * @return 是否成功
     */
    boolean calculateAndSaveDailyRwb(Long driverId, LocalDate calculateDate);

    /**
     * 获取司机指定日期的RWB记录
     */
    DriverRwbDaily getByDriverIdAndDate(Long driverId, LocalDate calculateDate);

    /**
     * 获取指定日期的所有RWB记录
     */
    List<DriverRwbDaily> getByDate(LocalDate calculateDate);

    /**
     * 获取司机实时连续安全驾驶里程
     * 基于最新计算日期后的数据实时计算
     * @param driverId 司机ID
     * @return 实时连续安全驾驶里程
     */
    Integer getRealTimeContinuousSafeMileage(Long driverId);
}
