package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.entity.DriverRwbExchangeRecord;
import com.dr.driver.service.mapper.DriverRwbExchangeRecordMapper;
import com.dr.driver.service.service.DriverRwbExchangeRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@RequiredArgsConstructor
public class DriverRwbExchangeRecordServiceImpl extends ServiceImpl<DriverRwbExchangeRecordMapper, DriverRwbExchangeRecord> implements DriverRwbExchangeRecordService {

    @Override
    public BigDecimal getMonthlyUsedRwb(Long driverId, String month) {
        try {
            return baseMapper.selectMonthlyUsedRwb(driverId, month);
        } catch (Exception e) {
            log.error("查询当月已使用RWB失败，driverId: {}, month: {}, 错误: {}", driverId, month, e.getMessage(), e);
            return BigDecimal.ZERO;
        }
    }

    @Override
    public BigDecimal getMonthlyExchangedKwh(Long driverId, String month) {
        try {
            return baseMapper.selectMonthlyExchangedKwh(driverId, month);
        } catch (Exception e) {
            log.error("查询当月已兑换电量失败，driverId: {}, month: {}, 错误: {}", driverId, month, e.getMessage(), e);
            return BigDecimal.ZERO;
        }
    }

    @Override
    public boolean hasExchangedToday(Long driverId, String today) {
        try {
            LocalDate todayDate = LocalDate.parse(today);
            return baseMapper.selectTodayExchangeCount(driverId, todayDate.atStartOfDay(), todayDate.atTime(LocalTime.MAX)) > 0;
        } catch (Exception e) {
            log.error("查询今日是否已兑换失败，driverId: {}, today: {}, 错误: {}", driverId, today, e.getMessage(), e);
            return false;
        }
    }

    @Override
    public boolean createExchangeRecord(DriverRwbExchangeRecord record) {
        try {
            record.setCreateTime(LocalDateTime.now());
            record.setUpdateTime(LocalDateTime.now());
            return this.save(record);
        } catch (Exception e) {
            log.error("创建兑换记录失败，driverId: {}, 错误: {}", record.getDriverId(), e.getMessage(), e);
            return false;
        }
    }

    @Override
    public int getTodayExchangeCount(Long driverId, String today) {
        try {
            LocalDate todayDate = LocalDate.parse(today);
            Integer count = baseMapper.selectTodayExchangeCount(driverId, todayDate.atStartOfDay(), todayDate.atTime(LocalTime.MAX));
            return count != null ? count : 0;
        } catch (Exception e) {
            log.error("查询今日兑换次数失败，driverId: {}, today: {}, 错误: {}", driverId, today, e.getMessage(), e);
            return 0;
        }
    }

    @Override
    public BigDecimal getTodayUsedRwb(Long driverId, String today) {
        try {
            LocalDate todayDate = LocalDate.parse(today);
            BigDecimal total = baseMapper.selectTodayUsedRwb(driverId, todayDate.atStartOfDay(), todayDate.atTime(LocalTime.MAX));
            return total != null ? total : BigDecimal.ZERO;
        } catch (Exception e) {
            log.error("查询今日使用RWB失败，driverId: {}, today: {}, 错误: {}", driverId, today, e.getMessage(), e);
            return BigDecimal.ZERO;
        }
    }
}
