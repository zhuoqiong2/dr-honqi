package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.entity.DriverMonthlyStats;
import com.dr.driver.service.entity.DriverVehicleOrderAlarmDetail;
import com.dr.driver.service.mapper.*;
import com.dr.driver.service.service.DriverMonthlyStatsService;
import com.dr.driver.service.service.DriverVehicleOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 司机月度统计服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverMonthlyStatsServiceImpl extends ServiceImpl<DriverMonthlyStatsMapper, DriverMonthlyStats> implements DriverMonthlyStatsService {





    @Override
    public DriverMonthlyStats getOrCreateCurrentMonth(Long driverId) {
        if (driverId == null) {
            return null;
        }
        String currentMonth = YearMonth.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        return getOrCreateByMonth(driverId, currentMonth);
    }

    @Override
    public DriverMonthlyStats getByDriverIdAndMonth(Long driverId, String month) {
        if (driverId == null || month == null) {
            return null;
        }
        LambdaQueryWrapper<DriverMonthlyStats> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DriverMonthlyStats::getDriverId, driverId);
        wrapper.eq(DriverMonthlyStats::getStatisticsMonth, month);
        return getOne(wrapper);
    }

    private DriverMonthlyStats getOrCreateByMonth(Long driverId, String month) {
        DriverMonthlyStats stats = getByDriverIdAndMonth(driverId, month);
        if (stats == null) {
            stats = new DriverMonthlyStats();
            stats.setDriverId(driverId);
            stats.setStatisticsMonth(month);
            stats.setMonthlyPowerSwapCount(0);
            stats.setMonthlyWorkDays(0);
            stats.setMonthlyMileage(BigDecimal.ZERO);
            stats.setMonthlyPosAmount(BigDecimal.ZERO);
            stats.setSwapBonus(0);
            stats.setAttendanceBonus(0);
            stats.setIsConverted(0);
            stats.setCreateTime(LocalDateTime.now());
            save(stats);
            log.info("创建月度统计数据 driverId:{}, month:{}", driverId, month);
        }
        return stats;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addMonthlyData(Long driverId, LocalDate calculateDate, BigDecimal dayMileage, BigDecimal dayPosAmount, Integer daySwapCount, boolean hasWorkDay) {
        if (driverId == null || calculateDate == null) {
            return;
        }
        // 根据计算日期确定月份
        String month = calculateDate.format(DateTimeFormatter.ofPattern("yyyyMM"));
        addMonthlyDataToMonth(driverId, month, dayMileage, dayPosAmount, daySwapCount, hasWorkDay);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addMonthlyData(Long driverId, BigDecimal dayMileage, BigDecimal dayPosAmount, Integer daySwapCount, boolean hasWorkDay) {
        // 默认使用当前月份
        String currentMonth = YearMonth.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        addMonthlyDataToMonth(driverId, currentMonth, dayMileage, dayPosAmount, daySwapCount, hasWorkDay);
    }

    /**
     * 累加指定月份的数据
     */
    private void addMonthlyDataToMonth(Long driverId, String month, BigDecimal dayMileage, BigDecimal dayPosAmount, Integer daySwapCount, boolean hasWorkDay) {
        // 检查是否有需要更新的数据
        boolean needUpdate = (dayMileage != null && dayMileage.compareTo(BigDecimal.ZERO) != 0)
                || (dayPosAmount != null && dayPosAmount.compareTo(BigDecimal.ZERO) != 0)
                || (daySwapCount != null && daySwapCount > 0)
                || hasWorkDay;

        if (!needUpdate) {
            log.info("没有需要更新的数据 driverId:{}, month:{}", driverId, month);
            return;
        }

        // 使用MyBatis原子更新（包含创建记录），避免并发问题
        int updated = baseMapper.atomicAddMonthlyData(driverId, month, dayMileage, dayPosAmount, daySwapCount, hasWorkDay);
        log.info("原子更新月度统计 driverId:{}, month:{}, 本次加: mileage={}, pos={}, swaps={}, workDays={}, affectedRows={}",
                driverId, month, dayMileage, dayPosAmount, daySwapCount, hasWorkDay ? 1 : 0, updated);

        // 重新查询获取最新值用于日志
        DriverMonthlyStats stats = getByDriverIdAndMonth(driverId, month);
        log.info("更新后月度统计 driverId:{}, month:{}, mileage={}, pos={}, swaps={}, workDays={}",
                driverId, month, stats.getMonthlyMileage(), stats.getMonthlyPosAmount(),
                stats.getMonthlyPowerSwapCount(), stats.getMonthlyWorkDays());
    }

    @Override
    public int[] getLastMonthUnconvertedBonus(Long driverId) {
        if (driverId == null) {
            return new int[]{0, 0};
        }
        // 获取上个月的统计
        String lastMonth = YearMonth.now().minusMonths(1).format(DateTimeFormatter.ofPattern("yyyyMM"));
        DriverMonthlyStats stats = getByDriverIdAndMonth(driverId, lastMonth);

        if (stats == null || stats.getIsConverted() == null || stats.getIsConverted() == 1) {
            // 没有记录或已换算，返回0
            return new int[]{0, 0};
        }

        int swapBonus = stats.getSwapBonus() != null ? stats.getSwapBonus() : 0;
        int attendanceBonus = stats.getAttendanceBonus() != null ? stats.getAttendanceBonus() : 0;
        return new int[]{swapBonus, attendanceBonus};
    }

    @Override
    public void markAsConverted(Long driverId) {


        if (driverId == null) {
            return;
        }
        String lastMonth = YearMonth.now().minusMonths(1).format(DateTimeFormatter.ofPattern("yyyyMM"));
        DriverMonthlyStats stats = getByDriverIdAndMonth(driverId, lastMonth);

        if (stats != null) {
            stats.setIsConverted(1);
            updateById(stats);
            log.info("标记为已换算 driverId:{}, month:{}", driverId, lastMonth);
        }
    }

}