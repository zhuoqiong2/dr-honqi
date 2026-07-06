package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.DriverVehicleOrderEventDetail;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单事件详情Mapper
 *
 * @author lizhuoqiong
 * @since 2026-05-15
 */
public interface DriverVehicleOrderEventDetailMapper extends BaseMapper<DriverVehicleOrderEventDetail> {

    /**
     * 根据原始订单ID和分割日期查询记录
     *
     * @param originalOrderId 原始订单ID
     * @param splitDate   分割日期
     * @return 记录
     */
    DriverVehicleOrderEventDetail selectByOrderIdAndSplitDate(@Param("originalOrderId") Long originalOrderId, @Param("splitDate") LocalDate splitDate);

    /**
     * 批量查询指定订单的记录
     *
     * @param originalOrderIds 原始订单ID列表
     * @return 记录列表
     */
    List<DriverVehicleOrderEventDetail> selectByOrderIds(@Param("originalOrderIds") List<Long> originalOrderIds);

    /**
     * 查询指定日期范围的记录
     *
     * @param driverId   司机ID
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @return 记录列表
     */
    List<DriverVehicleOrderEventDetail> selectByDateRange(@Param("driverId") Long driverId,
                                          @Param("startDate") LocalDate startDate,
                                          @Param("endDate") LocalDate endDate);

    /**
     * 查询指定日期范围待结算的记录
     *
     * @param driverId   司机ID
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @return 待结算的记录列表
     */
    List<DriverVehicleOrderEventDetail> selectPendingByDateRange(@Param("driverId") Long driverId,
                                                @Param("startDate") LocalDate startDate,
                                                @Param("endDate") LocalDate endDate);

    /**
     * 查询订单的累计里程
     *
     * @param originalOrderId 原始订单ID
     * @return 累计里程
     */
    java.math.BigDecimal selectSumMileageByOrderId(@Param("originalOrderId") Long originalOrderId);

    /**
     * 根据开始时间和结束时间查询记录
     *
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @param vehicleId 车辆ID
     * @return 记录列表
     */
    List<DriverVehicleOrderEventDetail> selectByTimeRange(@Param("startTime") LocalDateTime startTime,
                                        @Param("endTime") LocalDateTime endTime,
                                        @Param("vehicleId") Long vehicleId);
}