package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.entity.DriverVehicleOrder;
import com.dr.driver.service.mapper.DriverVehicleOrderMapper;
import com.dr.driver.service.service.DriverVehicleOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class DriverVehicleOrderServiceImpl extends ServiceImpl<DriverVehicleOrderMapper, DriverVehicleOrder> implements DriverVehicleOrderService {

    @Override
    public BigDecimal selectDailyPosAndCashSummary(Long driverId,String date) {
        return baseMapper.selectDailyPosAndCashSummaryByDriverId(driverId, date);
    }
}