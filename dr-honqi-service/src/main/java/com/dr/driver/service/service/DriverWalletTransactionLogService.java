package com.dr.driver.service.service;

import com.dr.driver.service.entity.DriverWalletTransactionLog;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dr.driver.service.dto.WalletBillDetailRequestDTO;

/**
 * <p>
 * 资金流水记录表 服务类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
public interface DriverWalletTransactionLogService extends IService<DriverWalletTransactionLog> {

    /**
     * 查询钱包账单明细（App端）
     * @param driverId 司机ID
     * @param requestDTO 查询参数
     * @return 分页交易日志列表
     */
    IPage<DriverWalletTransactionLog> appGetWalletBillDetail(Long driverId, WalletBillDetailRequestDTO requestDTO);

}
