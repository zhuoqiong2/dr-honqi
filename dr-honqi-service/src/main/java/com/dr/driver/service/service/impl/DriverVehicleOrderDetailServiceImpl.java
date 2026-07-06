package com.dr.driver.service.service.impl;

import com.dr.driver.service.entity.DriverVehicleOrderDetail;
import com.dr.driver.service.mapper.DriverVehicleOrderDetailMapper;
import com.dr.driver.service.service.DriverVehicleOrderDetailService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 出租车营运明细数据表 服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverVehicleOrderDetailServiceImpl extends ServiceImpl<DriverVehicleOrderDetailMapper, DriverVehicleOrderDetail> implements DriverVehicleOrderDetailService {

    private final DriverVehicleOrderDetailMapper driverVehicleOrderDetailMapper;

    @Override
    public List<DriverVehicleOrderDetail> getByOrderNo(String orderNo) {
        return this.lambdaQuery()
                .eq(DriverVehicleOrderDetail::getOrderNo, orderNo)
                .orderByDesc(DriverVehicleOrderDetail::getCreateTime)
                .list();
    }

    @Override
    public List<DriverVehicleOrderDetail> getByVehNum(String vehNum) {
        return this.lambdaQuery()
                .eq(DriverVehicleOrderDetail::getVehNum, vehNum)
                .orderByDesc(DriverVehicleOrderDetail::getBeginTime)
                .list();
    }

    @Override
    public List<DriverVehicleOrderDetail> getByVehNumAndTimeRange(String vehNum, LocalDateTime beginTime, LocalDateTime endTime) {
        return this.lambdaQuery()
                .eq(DriverVehicleOrderDetail::getVehNum, vehNum)
                .between(DriverVehicleOrderDetail::getBeginTime, beginTime, endTime)
                .orderByDesc(DriverVehicleOrderDetail::getBeginTime)
                .list();
    }

    @Override
    public List<DriverVehicleOrderDetail> getByTenantNo(String tenantNo) {
        return this.lambdaQuery()
                .eq(DriverVehicleOrderDetail::getTenantNo, tenantNo)
                .orderByDesc(DriverVehicleOrderDetail::getCreateTime)
                .list();
    }

}
