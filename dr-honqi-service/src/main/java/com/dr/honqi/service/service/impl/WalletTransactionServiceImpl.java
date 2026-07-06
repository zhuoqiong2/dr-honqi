package com.dr.honqi.service.service.impl;

import com.dr.honqi.service.entity.DriverWalletTransactionLog;
import com.dr.honqi.service.mapper.DriverWalletTransactionLogMapper;
import com.dr.honqi.service.service.WalletTransactionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 钱包交易服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WalletTransactionServiceImpl implements WalletTransactionService {

    private final DriverWalletTransactionLogMapper driverWalletTransactionLogMapper;

    @Override
    public boolean saveTransactionLog(DriverWalletTransactionLog transactionLog) {
        log.info("保存钱包交易日志: {}", transactionLog);
        try {
            int result = driverWalletTransactionLogMapper.insert(transactionLog);
            return result > 0;
        } catch (Exception e) {
            log.error("保存钱包交易日志失败: {}", e.getMessage(), e);
            return false;
        }
    }

}
