package com.dr.driver.service.service.impl;

import com.dr.driver.service.entity.DriverWalletTransactionLog;
import com.dr.driver.service.mapper.DriverWalletTransactionLogMapper;
import com.dr.driver.service.service.DriverWalletTransactionLogService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.driver.service.dto.WalletBillDetailRequestDTO;

/**
 * <p>
 * 资金流水记录表 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverWalletTransactionLogServiceImpl extends ServiceImpl<DriverWalletTransactionLogMapper, DriverWalletTransactionLog> implements DriverWalletTransactionLogService {

    @Override
    public IPage<DriverWalletTransactionLog> appGetWalletBillDetail(Long driverId, WalletBillDetailRequestDTO requestDTO) {
        try {
            // 创建分页对象
            Page<DriverWalletTransactionLog> pageObject = new Page<>(requestDTO.getPage(), requestDTO.getPageSize());

            // 构建查询条件
            LambdaQueryWrapper<DriverWalletTransactionLog> queryWrapper = new LambdaQueryWrapper<>();

            // 只查询当前司机的交易记录
            queryWrapper.eq(DriverWalletTransactionLog::getDriverId, driverId);

            // 交易类型查询
            if (requestDTO.getTransactionType() != null) {
                queryWrapper.eq(DriverWalletTransactionLog::getTransactionType, requestDTO.getTransactionType());
            }

            // 交易状态查询
            if (requestDTO.getTransactionStatus() != null) {
                queryWrapper.eq(DriverWalletTransactionLog::getTransactionStatus, requestDTO.getTransactionStatus());
            }

            // 按创建时间倒序排序，最新的在前
            queryWrapper.orderByDesc(DriverWalletTransactionLog::getCreateTime);

            // 执行查询
            IPage<DriverWalletTransactionLog> result = this.page(pageObject, queryWrapper);

            log.info("查询钱包账单明细成功: driverId={}, page={}, pageSize={}, total={}", 
                    driverId, requestDTO.getPage(), requestDTO.getPageSize(), result.getTotal());

            return result;
        } catch (Exception e) {
            log.error("查询钱包账单明细异常: driverId={}, error={}", driverId, e.getMessage(), e);
            throw e;
        }
    }

}
