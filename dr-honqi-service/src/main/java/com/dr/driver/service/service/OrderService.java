package com.dr.driver.service.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.driver.common.common.dto.PageDTO;
import com.dr.driver.common.common.dto.request.app.AppOrderListRequest;
import com.dr.driver.common.common.dto.OrderPageParamDTO;
import com.dr.driver.common.common.dto.response.AdminOrderResponse;
import com.dr.driver.common.common.dto.response.app.DriverLatestOrderResponse;
import com.dr.driver.common.common.dto.response.app.DriverOrderListResponse;
import com.dr.driver.service.entity.DriverVehicleOrder;
import com.dr.driver.service.entity.DriverVehicleOrderDetail;
import com.dr.driver.service.entity.OrderWithVehicleInfo;
import com.baomidou.mybatisplus.extension.service.IService;
import io.lettuce.core.dynamic.annotation.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 租车订单表 服务类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-22
 */
public interface OrderService extends IService<DriverVehicleOrder> {

    /**
     * 审批订单
     * @param orderId 订单ID
     * @return 审批结果
     */
    Map<String, Object> reviewOrder(Long orderId, Integer orderStatus, String remarks);

    /**
     * 获取用户在租用中的订单
     * @param driverId 司机ID
     * @return 租用中的订单列表
     */
    List<DriverVehicleOrder> getRentingOrdersByDriverId(Long driverId);

    /**
     * 获取用户在租用中的订单（包含车辆信息）
     * @param driverId 司机ID
     * @return 租用中的订单详情列表
     */
    List<Map<String, Object>> getRentingOrdersWithVehicleInfoByDriverId(Long driverId);

    /**
     * 获取用户的所有订单
     * @param driverId 司机ID
     * @return 订单列表
     */
    List<DriverVehicleOrder> getAllOrdersByDriverId(Long driverId);

    /**
     * 分页查询用户订单列表
     * @param request 查询请求
     * @return 分页订单列表
     */
    PageDTO<DriverOrderListResponse> getOrderPageList(AppOrderListRequest request);

    /**
     * 获取所有order_status为1的订单（包含车辆信息）
     * @return 租用中订单及车辆信息列表
     */
    List<OrderWithVehicleInfo> getAllRentingOrdersWithVehicleInfo();

    /**
     * 获取已结单但未结算的订单（actual_return_time不为空且daily_settle_status为0或null）
     * @return 未结算订单列表
     */
    List<OrderWithVehicleInfo> getUnsettledOrdersWithVehicleInfo();

    /**
     * 根据条件查询订单（含车辆信息）
     */
    List<OrderWithVehicleInfo> getOrdersByConditions(List<Long> driverIds, List<Long> vids, String startTime, String endTime);

    List<DriverVehicleOrderDetail> appByOrderNoFindOrderDetailList(String orderNo);

    /**
     * 更新订单的营运里程
     * @param orderId 订单ID
     * @param additionalMileage 新增的里程数
     * @return 是否更新成功
     */
    boolean updateMileMeterTotal(Long orderId, BigDecimal additionalMileage);

    /**
     * 更新订单的driving_mileage（行驶里程）
     * @param orderId 订单ID
     * @param mileage 行驶里程
     * @return 是否更新成功
     */
    boolean updateDrivingMileage(Long orderId, BigDecimal mileage);

    /**
     * 更新订单的里程数（同时更新mileMeterTotal累加和drivingMileage）
     * @param orderId 订单ID
     * @param mileage 里程数
     * @return 是否更新成功
     */
    boolean updateMileage(Long orderId, BigDecimal mileage);

    /**
     * 统计司机指定月份的出勤天数
     * 根据订单的日期统计每天是否有订单，有订单即为出勤
     * @param driverId 司机ID
     * @param yearMonth 年月，格式YYYYMM
     * @return 出勤天数
     */
    int countMonthlyShifts(Long driverId, String yearMonth);

    /**
     * 统计司机指定月份的连续出勤天数
     * 从月末往前数，计算连续有订单的天数
     * @param driverId 司机ID
     * @param yearMonth 年月，格式YYYYMM
     * @return 连续出勤天数
     */
    int countContinuousAttendanceDays(Long driverId, String yearMonth);

    /**
     * 统计司机指定月份的行驶里程
     * @param driverId 司机ID
     * @param yearMonth 年月，格式YYYYMM
     * @return 月度行驶里程
     */
    BigDecimal sumMonthlyDrivingMileage(Long driverId, String yearMonth);

    /**
     * 统计司机指定月份的POS打表金额
     * @param driverId 司机ID
     * @param yearMonth 年月，格式YYYYMM
     * @return 月度POS打表金额
     */
    BigDecimal sumMonthlyPosMoney(Long driverId, String yearMonth);

    /**
     * 获取司机的累计数据（从所有订单汇总）
     * @param driverId 司机ID
     * @return 累计数据Map，包含：totalMileage(总里程), totalPosAmount(POS总金额), totalOrderCount(总订单数)
     */
    Map<String, Object> getCumulativeStatsFromOrders(Long driverId);

    /**
     * 统计司机的累计换电次数
     * @param driverId 司机ID
     * @return 累计换电次数
     */
    int countTotalPowerSwapByDriverId(Long driverId);

    /**
     * 统计司机的累计出勤次数（已完成的订单数）
     * @param driverId 司机ID
     * @return 累计出勤次数
     */
    int countCompletedOrdersByDriverId(Long driverId);

    /**
     * 统计司机的累计出勤次数（按actual_return_time去重）
     * 一天只算一次出勤
     * @param driverId 司机ID
     * @return 累计出勤天数
     */
    int countCompletedWorkDaysByDriverId(Long driverId);

    /**
     * 统计司机当月出勤天数（按actual_return_time去重）
     * 一天只算一次出勤
     * @param driverId 司机ID
     * @return 当月出勤天数
     */
    int countCurrentMonthWorkDaysByDriverId(Long driverId);

    /**
     * 更新订单的安全驾驶违规状态
     * @param orderId 订单ID
     * @param hasViolation 是否有违规：0-无，1-有
     * @return 是否更新成功
     */
    boolean updateHasViolation(Long orderId, Integer hasViolation);

    /**
     * 获取司机指定日期范围的订单统计数据
     * @param driverId 司机ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 统计数据Map，包含orderCount(订单数), totalMileage(总里程), totalPosAmount(POS总金额)
     */
    Map<String, Object> getDailyStatsByDriverId(Long driverId, LocalDateTime startTime, LocalDateTime endTime);


    Integer lastMonthOrderCount(Long driverId);

    /**
     * 获取当月出勤天数（班数）
     * @param driverId 司机ID
     * @return 当月出勤天数
     */
    Integer currentMonthOrderCount(Long driverId);

    /**
     * 获取用户最新的一笔订单
     * @param driverId 司机ID
     * @return 订单信息
     */
    DriverLatestOrderResponse getLatestOrder(Long driverId);

    /**
     * 根据车牌号获取最后一笔订单
     * @param licensePlate 车牌号
     * @return 订单信息
     */
    DriverLatestOrderResponse getLastOrderByPlate(String licensePlate);

    /**
     * 后台管理分页查询订单列表（含司机用户名和车牌号）
     * @param page 分页参数
     * @return 分页订单列表（含关联信息）
     */
    IPage<AdminOrderResponse> getAdminOrderPageList(Page<DriverVehicleOrder> page, OrderPageParamDTO pageDTO);

    /**
     * 查询订单列表用于导出
     */
    List<Map<String, Object>> getOrderListForExport(OrderPageParamDTO pageDTO);

    /**
     * 数据看板：按日期范围统计订单数据
     */
    Map<String, Object> getOrderStatsByDateRange(String startDate, String endDate);

    /**
     * 数据看板：订单总计
     */
    Map<String, Object> getOrderStatsTotal();

    /**
     * 数据看板：按日期范围统计活跃司机数
     */
    Long getActiveDriverCountByDateRange(String startDate, String endDate);

    /**
     * 批量创建订单
     * @param orderList 订单列表
     * @return 创建结果
     */
    Map<String, Object> batchCreateOrders(List<Map<String, Object>> orderList);

    /**
     * 根据车牌号模糊查询车辆列表（下拉用）
     * @param licensePlate 车牌号（模糊查询）
     * @return 车辆列表
     */
    List<Map<String, Object>> listVehiclesByLicensePlate(String licensePlate);

}
