package com.dr.driver.service.service;

import com.dr.driver.service.entity.VehicleCharge;
import com.baomidou.mybatisplus.extension.service.IService;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * <p>
 * 车辆充电记录表 服务类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
public interface VehicleChargeService extends IService<VehicleCharge> {

    /**
     * 统计司机的累计充电次数
     * @param driverId 司机ID
     * @return 累计充电次数
     */
    int countTotalChargingByDriverId(Long driverId);

    /**
     * 获取司机指定日期范围的充换电统计数据
     * @param driverId 司机ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 统计数据Map，包含powerSwapCount(换电次数,type=2), chargingCount(充电次数,type=1)
     */
    Map<String, Object> getDailyChargeStatsByDriverId(Long driverId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 数据看板：按日期范围统计充电换电数据
     */
    Map<String, Object> getChargingStatsByDateRange(String startDate, String endDate);

    /**
     * 数据看板：充电换电总计
     */
    Map<String, Object> getChargingStatsTotal();

}
