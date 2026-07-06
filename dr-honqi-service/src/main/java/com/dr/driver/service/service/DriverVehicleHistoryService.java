package com.dr.driver.service.service;

import com.dr.driver.service.entity.DriverVehicleHistory;
import com.baomidou.mybatisplus.extension.service.IService;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 车辆历史轨迹数据表 服务类
 */
public interface DriverVehicleHistoryService extends IService<DriverVehicleHistory> {

    /**
     * 根据车牌号查询车辆历史轨迹
     * @param vehNum 车牌号
     * @return 车辆历史轨迹列表
     */
    List<DriverVehicleHistory> getByVehNum(String vehNum);

    /**
     * 根据车牌号和时间范围查询车辆历史轨迹
     * @param vehNum 车牌号
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 车辆历史轨迹列表
     */
    List<DriverVehicleHistory> getByVehNumAndTimeRange(String vehNum, LocalDateTime beginTime, LocalDateTime endTime);

    /**
     * 根据订单编号查询车辆历史轨迹
     * @param orderNo 订单编号
     * @return 车辆历史轨迹列表
     */
    List<DriverVehicleHistory> getByOrderNo(String orderNo);
}