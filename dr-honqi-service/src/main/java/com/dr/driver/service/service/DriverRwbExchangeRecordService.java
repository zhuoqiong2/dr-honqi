package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.DriverRwbExchangeRecord;

import java.math.BigDecimal;

/**
 * RWB兑换记录服务类
 */
public interface DriverRwbExchangeRecordService extends IService<DriverRwbExchangeRecord> {

    /**
     * 查询当月已使用的RWB数量
     * @param driverId 司机ID
     * @param month 月份(YYYYMM)
     * @return 当月已使用的RWB数量
     */
    BigDecimal getMonthlyUsedRwb(Long driverId, String month);

    /**
     * 查询当月已兑换的电量度数
     * @param driverId 司机ID
     * @param month 月份(YYYYMM)
     * @return 当月已兑换的电量度数
     */
    BigDecimal getMonthlyExchangedKwh(Long driverId, String month);

    /**
     * 查询今日是否已兑换
     * @param driverId 司机ID
     * @param today 日期(YYYY-MM-DD)
     * @return 是否已兑换
     */
    boolean hasExchangedToday(Long driverId, String today);

    /**
     * 创建兑换记录
     * @param record 兑换记录
     * @return 是否创建成功
     */
    boolean createExchangeRecord(DriverRwbExchangeRecord record);

    /**
     * 查询今日已兑换次数
     * @param driverId 司机ID
     * @param today 日期(YYYY-MM-DD)
     * @return 今日已兑换次数
     */
    int getTodayExchangeCount(Long driverId, String today);

    /**
     * 查询今日已使用的RWB数量
     * @param driverId 司机ID
     * @param today 日期(YYYY-MM-DD)
     * @return 今日已使用的RWB数量
     */
    BigDecimal getTodayUsedRwb(Long driverId, String today);
}
