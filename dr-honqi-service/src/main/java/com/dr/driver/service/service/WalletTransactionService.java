package com.dr.driver.service.service;

import com.dr.driver.service.entity.DriverWalletTransactionLog;

/**
 * 钱包交易服务接口
 */
public interface WalletTransactionService {

    /**
     * 保存钱包交易日志
     * @param transactionLog 交易日志对象
     * @return 是否保存成功
     */
    boolean saveTransactionLog(DriverWalletTransactionLog transactionLog);

}
