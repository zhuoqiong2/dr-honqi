package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.driver.common.common.dto.DriverRwbTransactionLogPageDTO;
import com.dr.driver.service.entity.DriverRwbTransactionLog;
import com.dr.driver.service.mapper.DriverRwbTransactionLogMapper;
import com.dr.driver.service.service.DriverRwbTransactionLogService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * RWB变动流水表 服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverRwbTransactionLogServiceImpl extends ServiceImpl<DriverRwbTransactionLogMapper, DriverRwbTransactionLog> implements DriverRwbTransactionLogService {

    @Override
    public void createLog(Long driverId, BigDecimal rwbAmount, Integer transactionType, String transactionDate, String remark) {
        createLog(driverId, rwbAmount, null, null, transactionType, transactionDate, remark);
    }

    @Override
    public void createLog(Long driverId, BigDecimal rwbAmount, BigDecimal frontRwbBalance, BigDecimal afterRwbBalance,
                        Integer transactionType, String transactionDate, String remark) {
        DriverRwbTransactionLog rwbLog = new DriverRwbTransactionLog();
        rwbLog.setDriverId(driverId);
        rwbLog.setRwbAmount(rwbAmount);
        rwbLog.setFrontRwbBalance(frontRwbBalance);
        rwbLog.setAfterRwbBalance(afterRwbBalance);
        rwbLog.setTransactionType(transactionType);
        rwbLog.setTransactionDate(transactionDate);
        rwbLog.setRemark(remark);
        rwbLog.setCreateTime(LocalDateTime.now());

        save(rwbLog);
        log.info("记录RWB流水成功，driverId: {}, 变动: {}, 类型: {}", driverId, rwbAmount, transactionType);
    }

    @Override
    public IPage<DriverRwbTransactionLog> selectPage(DriverRwbTransactionLogPageDTO pageDTO) {
        Integer page = pageDTO.getPage();
        Integer pageSize = pageDTO.getPageSize();
        // 手动分页实现
        int offset = (page - 1) * pageSize;
        List<DriverRwbTransactionLog> list = baseMapper.selectPageList(pageDTO, offset, pageSize);
        long total = baseMapper.selectCount(pageDTO);
        log.info("RWB账变记录分页查询: page={}, pageSize={}, offset={}, total={}, records={}", page, pageSize, offset, total, list.size());

        Page<DriverRwbTransactionLog> pageResult = new Page<>(page, pageSize, total);
        pageResult.setRecords(list);
        return pageResult;
    }
}