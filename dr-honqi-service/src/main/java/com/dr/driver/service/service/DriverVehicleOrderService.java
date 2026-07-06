package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.DriverVehicleOrder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface DriverVehicleOrderService extends IService<DriverVehicleOrder> {

    /**
     * 查询司机在指定日期范围的每日POS和现金汇总
     * @param driverId 司机ID
     * @param date 时间
     * @return 每日汇总列表
     */
    BigDecimal selectDailyPosAndCashSummary(Long driverId,String date);

}
