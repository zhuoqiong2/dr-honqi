package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.entity.DriverCumulativeData;
import com.dr.driver.service.mapper.DriverCumulativeDataMapper;
import com.dr.driver.service.mapper.DriverCumulativeDataMapper.AtomicSaveData;
import com.dr.driver.service.service.DriverCumulativeDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 司机累计数据服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverCumulativeDataServiceImpl extends ServiceImpl<DriverCumulativeDataMapper, DriverCumulativeData> implements DriverCumulativeDataService {

    private final DriverCumulativeDataMapper driverCumulativeDataMapper;

    @Override
    public DriverCumulativeData getByDriverId(Long driverId) {
        if (driverId == null) {
            return null;
        }
        LambdaQueryWrapper<DriverCumulativeData> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DriverCumulativeData::getDriverId, driverId);
        return getOne(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addDailyData(Long driverId, BigDecimal dayMileage, BigDecimal dayPosAmount, Integer daySwapCount, Integer dayChargeCount, boolean hasWorkDay) {
        if (driverId == null) {
            return;
        }

        // 构建原子保存数据
        AtomicSaveData data = new AtomicSaveData();
        data.setDriverId(driverId);
        data.setDayMileage(dayMileage != null ? dayMileage : BigDecimal.ZERO);
        data.setDayPosAmount(dayPosAmount != null ? dayPosAmount : BigDecimal.ZERO);
        data.setDaySwapCount(daySwapCount != null ? daySwapCount : 0);
        data.setDayChargeCount(dayChargeCount != null ? dayChargeCount : 0);
        data.setHasWorkDay(hasWorkDay);

        // 使用原子操作，避免并发问题
        int affected = driverCumulativeDataMapper.atomicSaveOrUpdate(data);
        log.info("原子更新司机累计数据 driverId:{}, mileage:{}, pos:{}, swap:{}, charge:{}, workDay:{}, affected:{}",
                driverId, dayMileage, dayPosAmount, daySwapCount, dayChargeCount, hasWorkDay, affected);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void initOrSyncFromDriverUser(Long driverId, BigDecimal mileageTotal) {
        if (driverId == null) {
            return;
        }

        DriverCumulativeData cumulativeData = getByDriverId(driverId);

        if (cumulativeData == null) {
            // 首次创建，从driver_user同步
            cumulativeData = new DriverCumulativeData();
            cumulativeData.setDriverId(driverId);
            cumulativeData.setTotalMileage(mileageTotal != null ? mileageTotal : BigDecimal.ZERO);
            cumulativeData.setTotalPosAmount(BigDecimal.ZERO);
            cumulativeData.setTotalPowerSwapCount(0);
            cumulativeData.setTotalChargingCount(0);
            cumulativeData.setConsecutiveWorkDays(0);
            cumulativeData.setCreateTime(LocalDateTime.now());
            save(cumulativeData);
            log.info("初始化司机累计数据(从driver_user同步) driverId:{}, mileage:{}", driverId, mileageTotal);
        } else if (cumulativeData.getTotalMileage() == null || cumulativeData.getTotalMileage().compareTo(BigDecimal.ZERO) == 0) {
            // 如果累计数据为空，从driver_user同步
            cumulativeData.setTotalMileage(mileageTotal != null ? mileageTotal : BigDecimal.ZERO);
            updateById(cumulativeData);
            log.info("同步司机累计数据(从driver_user) driverId:{}, mileage:{}", driverId, mileageTotal);
        }
    }

    @Override
    public int[] getMonthlyStats(Long driverId) {
        // 月度统计现在通过driver_monthly_stats表获取
        // 该方法保留兼容，实际实现由DriverMonthlyStatsService提供
        return new int[]{0, 0};
    }

}