package com.dr.driver.service.service.impl;

import com.dr.driver.service.entity.VehicleCharge;
import com.dr.driver.service.mapper.VehicleChargeMapper;
import com.dr.driver.service.service.VehicleChargeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * <p>
 * 车辆充电记录表 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleChargeServiceImpl extends ServiceImpl<VehicleChargeMapper, VehicleCharge> implements VehicleChargeService {

    private final VehicleChargeMapper vehicleChargeMapper;
    @Override
    public int countTotalChargingByDriverId(Long driverId) {
        if (driverId == null) {
            return 0;
        }
        try {
            return vehicleChargeMapper.countTotalChargingByDriverId(driverId);
        } catch (Exception e) {
            log.error("统计司机 {} 累计充电次数失败: {}", driverId, e.getMessage(), e);
            return 0;
        }
    }

    @Override
    public Map<String, Object> getDailyChargeStatsByDriverId(Long driverId, LocalDateTime startTime, LocalDateTime endTime) {
        if (driverId == null || startTime == null || endTime == null) {
            return null;
        }
        try {
            Map<String, Object> result = vehicleChargeMapper.selectDailyChargeStatsByDriverId(driverId, startTime, endTime);
            if (result == null) {
                result = new HashMap<>();
                result.put("powerSwapCount", 0);
                result.put("chargingCount", 0);
            }
            return result;
        } catch (Exception e) {
            log.error("获取司机 {} 指定时间范围充换电统计失败: {}", driverId, e.getMessage(), e);
            return null;
        }
    }

    @Override
    public Map<String, Object> getChargingStatsByDateRange(String startDate, String endDate) {
        if (startDate == null || endDate == null) {
            return null;
        }
        try {
            Map<String, Object> result = vehicleChargeMapper.selectChargingStatsByDateRange(startDate, endDate);
            if (result == null) {
                result = new HashMap<>();
                result.put("chargeCount", 0);
                result.put("swapCount", 0);
            }
            return result;
        } catch (Exception e) {
            log.error("获取充电换电统计数据失败: {}", e.getMessage(), e);
            return null;
        }
    }

    @Override
    public Map<String, Object> getChargingStatsTotal() {
        try {
            Map<String, Object> result = vehicleChargeMapper.selectChargingStatsTotal();
            if (result == null) {
                result = new HashMap<>();
                result.put("chargeCount", 0);
                result.put("swapCount", 0);
            }
            return result;
        } catch (Exception e) {
            log.error("获取充电换电总计失败: {}", e.getMessage(), e);
            return null;
        }
    }

}
