package com.dr.driver.service.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.driver.common.common.dto.DriverRwbTransactionLogPageDTO;
import com.dr.driver.service.entity.DriverRwbTransactionLog;
import com.baomidou.mybatisplus.extension.service.IService;

import java.math.BigDecimal;

/**
 * RWB变动流水表 服务接口
 */
public interface DriverRwbTransactionLogService extends IService<DriverRwbTransactionLog> {

    /**
     * 记录RWB变动流水
     * @param driverId 司机ID
     * @param rwbAmount 变动数量（正数增加，负数减少）
     * @param transactionType 类型：0=日产出，1=兑换优惠券，2=购买免租，3=其他
     * @param transactionDate 变动日期
     * @param remark 备注
     */
    void createLog(Long driverId, BigDecimal rwbAmount, Integer transactionType, String transactionDate, String remark);

    /**
     * 记录RWB变动流水（带前后余额）
     * @param driverId 司机ID
     * @param rwbAmount 变动数量
     * @param frontRwbBalance 变动前余额
     * @param afterRwbBalance 变动后余额
     * @param transactionType 类型
     * @param transactionDate 变动日期
     * @param remark 备注
     */
    void createLog(Long driverId, BigDecimal rwbAmount, BigDecimal frontRwbBalance, BigDecimal afterRwbBalance,
                 Integer transactionType, String transactionDate, String remark);

    /**
     * 分页查询RWB账变记录（关联driver_user表）
     */
    IPage<DriverRwbTransactionLog> selectPage(DriverRwbTransactionLogPageDTO pageDTO);
}