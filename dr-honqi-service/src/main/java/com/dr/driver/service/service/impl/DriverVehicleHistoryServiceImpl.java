package com.dr.driver.service.service.impl;

import com.dr.driver.service.entity.DriverVehicleHistory;
import com.dr.driver.service.mapper.DriverVehicleHistoryMapper;
import com.dr.driver.service.service.DriverVehicleHistoryService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 车辆历史轨迹数据表 服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverVehicleHistoryServiceImpl extends ServiceImpl<DriverVehicleHistoryMapper, DriverVehicleHistory> implements DriverVehicleHistoryService {

    private final DriverVehicleHistoryMapper driverVehicleHistoryMapper;

    @Override
    public List<DriverVehicleHistory> getByVehNum(String vehNum) {
        return this.lambdaQuery()
                .eq(DriverVehicleHistory::getVehNum, vehNum)
                .orderByDesc(DriverVehicleHistory::getGpsTime)
                .list();
    }

    @Override
    public List<DriverVehicleHistory> getByVehNumAndTimeRange(String vehNum, LocalDateTime beginTime, LocalDateTime endTime) {
        return this.lambdaQuery()
                .eq(DriverVehicleHistory::getVehNum, vehNum)
                .between(DriverVehicleHistory::getGpsTime, beginTime, endTime)
                .orderByDesc(DriverVehicleHistory::getGpsTime)
                .list();
    }

    @Override
    public List<DriverVehicleHistory> getByOrderNo(String orderNo) {
        return this.lambdaQuery()
                .eq(DriverVehicleHistory::getOrderNo, orderNo)
                .orderByDesc(DriverVehicleHistory::getGpsTime)
                .list();
    }
}