package com.dr.driver.service.service;

import com.dr.driver.service.entity.DriverVehicleOrderDetail;
import com.baomidou.mybatisplus.extension.service.IService;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 出租车营运明细数据表 服务类
 */
public interface DriverVehicleOrderDetailService extends IService<DriverVehicleOrderDetail> {

    /**
     * 根据订单编号查询营运明细
     * @param orderNo 订单编号
     * @return 营运明细列表
     */
    List<DriverVehicleOrderDetail> getByOrderNo(String orderNo);

    /**
     * 根据车牌号查询营运明细
     * @param vehNum 车牌号
     * @return 营运明细列表
     */
    List<DriverVehicleOrderDetail> getByVehNum(String vehNum);

    /**
     * 根据车牌号和时间范围查询营运明细
     * @param vehNum 车牌号
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 营运明细列表
     */
    List<DriverVehicleOrderDetail> getByVehNumAndTimeRange(String vehNum, LocalDateTime beginTime, LocalDateTime endTime);

    /**
     * 根据所属单位查询营运明细
     * @param tenantNo 所属单位
     * @return 营运明细列表
     */
    List<DriverVehicleOrderDetail> getByTenantNo(String tenantNo);

}
