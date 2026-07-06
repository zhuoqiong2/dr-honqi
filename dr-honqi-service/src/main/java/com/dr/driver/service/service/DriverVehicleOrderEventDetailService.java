package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.DriverVehicleOrderEventDetail;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单事件详情服务接口
 *
 * @author lizhuoqiong
 * @since 2026-05-15
 */
public interface DriverVehicleOrderEventDetailService extends IService<DriverVehicleOrderEventDetail> {

    /**
     * 切割订单里程
     * 根据结算规则，将订单里程按天分割并计算RWB产出
     *
     * @param orderId   订单ID
     * @param splitDate 分割日期
     * @return 分割记录
     */
    DriverVehicleOrderEventDetail splitOrderMileage(Long orderId, LocalDate splitDate);

    /**
     * 计算指定时间段的里程
     * 调用IoT接口获取车辆在该时间段的里程
     *
     * @param vehicleId 车辆ID
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 里程
     */
    BigDecimal calculateSplitMileage(Long vehicleId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 计算指定时间段的里程和POS数据
     * 调用IoT接口获取车辆在该时间段的里程和POS电子支付金额
     *
     * @param vehicleId 车辆ID
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 里程和POS计算结果
     */
    MileageAndPos calculateMileageAndPos(Long vehicleId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 根据分割记录计算RWB产出
     *
     * @param orderId    订单ID
     * @param driverId  司机ID
     * @param mileage  里程
     * @return RWB产出
     */
    BigDecimal calculateRwbAmount(Long orderId, Long driverId, BigDecimal mileage);

    /**
     * 结算分割的RWB
     * 将待结算的分割记录标记为已结算
     *
     * @param splitId 分割记录ID
     * @return 是否成功
     */
    boolean settleSplitRwb(Long splitId);

    /**
     * 批量结算分割的RWB
     *
     * @param splitIds 分割记录ID列表
     * @return 成功数量
     */
    int batchSettleSplitRwb(List<Long> splitIds);

    /**
     * 查询订单的分割记录
     *
     * @param orderId 订单ID
     * @return 分割记录列表
     */
    List<DriverVehicleOrderEventDetail> listByOrderId(Long orderId);

    /**
     * 查询司机指定日期范围的分割记录
     *
     * @param driverId   司机ID
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @return 分割记录列表
     */
    List<DriverVehicleOrderEventDetail> listByDriverIdAndDateRange(Long driverId, LocalDate startDate, LocalDate endDate);

    /**
     * 查询司机指定日期范围待结算的分割记录
     *
     * @param driverId   司机ID
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @return 待结算的分割记录列表
     */
    List<DriverVehicleOrderEventDetail> listPendingByDriverIdAndDateRange(Long driverId, LocalDate startDate, LocalDate endDate);

    /**
     * 更新订单的lastSplitTime
     *
     * @param orderId      订单ID
     * @param lastSplitTime 上次切割时间
     * @return 是否成功
     */
    boolean updateLastSplitTime(Long orderId, LocalDateTime lastSplitTime);
}