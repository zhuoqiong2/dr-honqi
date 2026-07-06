package com.dr.driver.service.service;

import com.dr.driver.service.entity.DriverUser;

import java.math.BigDecimal;

/**
 * 钱包服务接口
 */
public interface WalletService {

    /**
     * 充值余额
     * @param driverId 司机ID
     * @param amount 充值金额
     * @param rechargeNo 充值单号
     * @param operationId 操作唯一标识，用于确保幂等性
     * @return 是否成功
     */
    boolean rechargeBalance(Long driverId, BigDecimal amount, String rechargeNo, String operationId);

    /**
     * 提现余额
     * @param driverId 司机ID
     * @param amount 提现金额
     * @param withdrawNo 提现单号
     * @param operationId 操作唯一标识，用于确保幂等性
     * @return 是否成功
     */
    boolean withdrawBalance(Long driverId, BigDecimal amount, String withdrawNo, String operationId);

    /**
     * 增加钱包余额
     * @param driverId 司机ID
     * @param amount 增加金额
     * @param remark 备注
     * @param transactionType 交易类型：0=充值，1=提现，2=租车，3=充电，4=换电，5-其他
     * @param operationId 操作唯一标识，用于确保幂等性
     * @return 是否成功
     */
    boolean addWalletAmountTotalBalance(Long driverId, BigDecimal amount, String remark, Integer transactionType, String operationId);

    /**
     * 减少钱包余额
     * @param driverId 司机ID
     * @param amount 减少金额
     * @param remark 备注
     * @param transactionType 交易类型：0=充值，1=提现，2=租车，3=充电，4=换电，5-其他
     * @param operationId 操作唯一标识，用于确保幂等性
     * @return 是否成功
     */
    boolean subtractWalletAmountTotalBalance(Long driverId, BigDecimal amount, String remark, Integer transactionType, String operationId);

    /**
     * 获取司机信息
     * @param driverId 司机ID
     * @return 司机信息
     */
    DriverUser getDriverUser(Long driverId);

}
