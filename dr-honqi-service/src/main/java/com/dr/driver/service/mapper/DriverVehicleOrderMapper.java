package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.driver.common.common.dto.OrderPageParamDTO;
import com.dr.driver.common.common.dto.response.AdminOrderResponse;
import com.dr.driver.common.common.dto.response.app.DriverLatestOrderResponse;
import com.dr.driver.service.entity.DriverVehicleOrder;
import com.dr.driver.service.entity.OrderWithVehicleInfo;
import io.lettuce.core.dynamic.annotation.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface DriverVehicleOrderMapper extends BaseMapper<DriverVehicleOrder> {

    /**
     * 分页查询用户订单列表（带查询条件）
     *
     * @param page            分页参数
     * @param driverId        司机ID
     * @param orderStatus     订单状态
     * @param settleStatus    结算状态（1-pos结算，2-日常结算）
     * @param startPickupTime 开工时间-开始
     * @param endPickupTime   开工时间-结束
     * @param startReturnTime 收工时间-开始
     * @param endReturnTime   收工时间-结束
     * @return 分页订单列表
     */
    IPage<Map<String, Object>> selectOrderPageList(Page<?> page, @Param("driverId") Long driverId,
                                                   @Param("orderStatus") Integer orderStatus,
                                                   @Param("settleStatus") Integer settleStatus,
                                                   @Param("licensePlate") String licensePlate,
                                                   @Param("startPickupTime") LocalDateTime startPickupTime,
                                                   @Param("endPickupTime") LocalDateTime endPickupTime,
                                                   @Param("startReturnTime") LocalDateTime startReturnTime,
                                                   @Param("endReturnTime") LocalDateTime endReturnTime);

    /**
     * 查询用户的所有订单及其车辆信息
     *
     * @param driverId 司机ID
     * @return 订单及车辆信息列表
     */
    List<Map<String, Object>> selectOrdersWithVehicleInfoByDriverId(Long driverId);

    /**
     * 查询用户的租用中订单及其车辆信息
     *
     * @param driverId 司机ID
     * @return 租用中订单及车辆信息列表
     */
    List<Map<String, Object>> selectRentingOrdersWithVehicleInfoByDriverId(Long driverId);

    /**
     * 查询所有order_status为1的订单及其车辆信息
     *
     * @return 租用中订单及车辆信息列表
     */
    List<OrderWithVehicleInfo> selectAllOrdersWithVehicleInfoByOrderStatus();

    /**
     * 查询已结单但未结算的订单（actual_return_time不为空且daily_settle_status为0或null）
     */
    List<OrderWithVehicleInfo> selectUnsettledOrdersWithVehicleInfo();

    /**
     * 根据条件查询订单及其车辆信息
     */
    List<OrderWithVehicleInfo> selectOrdersByConditions(@Param("driverIds") List<Long> driverIds, @Param("vids") List<Long> vids,
                                                        @Param("startTime") String startTime, @Param("endTime") String endTime);

    /**
     * 统计司机指定月份的行驶里程总和
     *
     * @param driverId  司机ID
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 月度行驶里程总和
     */
    BigDecimal selectMonthlyMileage(Long driverId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 统计司机指定月份的POS打表金额总和
     *
     * @param driverId  司机ID
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 月度POS打表金额总和
     */
    BigDecimal selectMonthlyPosMoney(Long driverId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 获取司机累计里程
     *
     * @param driverId 司机ID
     * @return 累计里程
     */
    BigDecimal sumTotalMileageByDriverId(Long driverId);

    /**
     * 获取司机累计POS交易
     *
     * @param driverId 司机ID
     * @return 累计POS交易
     */
    BigDecimal sumTotalPosAmountByDriverId(Long driverId);

    /**
     * 获取司机指定月份POS次数
     *
     * @param driverId 司机ID
     * @param month    月份(YYYYMM)
     * @return POS次数
     */
    int sumPosCountByDriverIdAndMonth(Long driverId, String month);

    /**
     * 获取司机指定月份的行驶里程总和
     *
     * @param driverId 司机ID
     * @param month    月份(YYYYMM)
     * @return 月度行驶里程总和
     */
    BigDecimal sumTotalMileageByDriverIdAndMonth(Long driverId, String month);

    /**
     * 获取司机指定月份的POS打表金额总和
     *
     * @param driverId 司机ID
     * @param month    月份(YYYYMM)
     * @return 月度POS打表金额总和
     */
    BigDecimal sumTotalPosAmountByDriverIdAndMonth(Long driverId, String month);

    /**
     * 统计司机的累计出勤次数（已完成的订单数）
     *
     * @param driverId 司机ID
     * @return 累计出勤次数
     */
    int countCompletedOrdersByDriverId(Long driverId);

    /**
     * 统计司机的累计出勤天数（按actual_return_time去重）
     *
     * @param driverId 司机ID
     * @return 累计出勤天数
     */
    int countCompletedWorkDaysByDriverId(Long driverId);

    /**
     * 统计司机当月出勤天数（按actual_return_time去重）
     *
     * @param driverId 司机ID
     * @return 当月出勤天数
     */
    int countCurrentMonthWorkDaysByDriverId(Long driverId);

    /**
     * 统计司机指定日期是否有安全驾驶违规
     *
     * @param driverId  司机ID
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 违规次数
     */
    int countViolationByDriverIdAndDateRange(Long driverId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 批量检查多个司机指定日期范围是否有租车记录
     *
     * @param driverIds 司机ID列表
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return Map<司机ID, 是否有租车>
     */
    Map<Long, Boolean> batchHasRentalByDriverIdsAndDateRange(List<Long> driverIds, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 批量检查多个司机指定日期范围是否有人脸识别记录
     *
     * @param driverIds 司机ID列表
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return Map<司机ID, 是否有人脸识别>
     */
    Map<Long, Boolean> batchHasFaceRecognitionByDriverIdsAndDateRange(List<Long> driverIds, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 批量统计多个司机在指定日期范围内的里程（按天分组）
     *
     * @param driverId  司机ID
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return List<Map> 包含date和mileage
     */
    List<Map<String, Object>> selectDailyMileageByDriverIdAndDateRange(Long driverId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 批量统计指定日期范围内每天的违规次数（按天分组）
     *
     * @param driverId  司机ID
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return List<Map> 包含date和violationCount
     */
    List<Map<String, Object>> selectDailyViolationByDriverIdAndDateRange(Long driverId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 获取司机指定日期范围的订单统计数据
     *
     * @param driverId  司机ID
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 统计数据Map，包含orderCount(订单数), totalMileage(总里程), totalPosAmount(POS总金额)
     */
    Map<String, Object> selectDailyStatsByDriverId(Long driverId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 批量查询指定月份范围的里程（按月分组）
     *
     * @param driverId   司机ID
     * @param startMonth 开始月份(YYYYMM)
     * @param endMonth   结束月份(YYYYMM)
     * @return List<Map> 包含month和mileage
     */
    List<Map<String, Object>> sumMileageByDriverIdAndMonthRange(Long driverId, String startMonth, String endMonth);

    /**
     * 批量查询指定月份范围的POS金额（按月分组）
     *
     * @param driverId   司机ID
     * @param startMonth 开始月份(YYYYMM)
     * @param endMonth   结束月份(YYYYMM)
     * @return List<Map> 包含month和posAmount
     */
    List<Map<String, Object>> sumPosAmountByDriverIdAndMonthRange(Long driverId, String startMonth, String endMonth);

    /**
     * 批量查询指定月份范围的POS次数（按月分组）
     *
     * @param driverId   司机ID
     * @param startMonth 开始月份(YYYYMM)
     * @param endMonth   结束月份(YYYYMM)
     * @return List<Map> 包含month和posCount
     */
    List<Map<String, Object>> sumPosCountByDriverIdAndMonthRange(Long driverId, String startMonth, String endMonth);

    /**
     * 获取司机指定月份的POS次数和现金次数
     *
     * @param driverId 司机ID
     * @param month    月份(YYYYMM)
     * @return Map包含posCount和cashCount
     */
    Map<String, BigDecimal> sumPosAndCashCountByDriverIdAndMonth(Long driverId, String month);

    /**
     * 获取司机所有月份的POS次数和现金次数
     *
     * @param driverId 司机ID
     * @return List<Map> 包含month, posCount, cashCount，按月份倒序
     */
    List<Map<String, Object>> sumPosAndCashCountByDriverIdAllMonths(Long driverId);

    /**
     * 根据条件查询司机租车订单列表（用于导出）
     *
     * @param driverId    司机ID
     * @param orderStatus 订单状态
     * @param startTime   开始时间
     * @param endTime     结束时间
     * @param excludeUsernames 排除的用户名列表
     * @return 司机租车订单列表
     */
    List<DriverVehicleOrder> selectListByConditions(@Param("driverId") Long driverId,
                                                    @Param("orderStatus") Integer orderStatus,
                                                    @Param("startTime") String startTime,
                                                    @Param("endTime") String endTime,
                                                    @Param("excludeUsernames") List<String> excludeUsernames);

    /**
     * 查询车辆最后一笔运行中订单
     *
     * @param vehicleId 车辆ID
     * @return 运行中订单
     */
    DriverVehicleOrder selectLastRunningOrderByVehicleId(@Param("vehicleId") Long vehicleId);

    /**
     * 查询订单列表用于导出（关联司机和车辆表）
     */
    List<Map<String, Object>> selectListForExport(@Param("pageDTO") OrderPageParamDTO pageDTO);

    /**
     * 查询司机是否有运行中的订单
     *
     * @param driverId 司机ID
     * @return 运行中订单
     */
    DriverVehicleOrder selectRunningOrderByDriverId(@Param("driverId") Long driverId);

    /**
     * 查询司机在指定车辆上的运行中订单
     *
     * @param driverId  司机ID
     * @param vehicleId 车辆ID
     * @return 运行中订单
     */
    DriverVehicleOrder selectRunningOrderByDriverIdAndVehicleId(@Param("driverId") Long driverId, @Param("vehicleId") Long vehicleId);

    /**
     * 查询未结算的订单（已结单且有POS金额但未结算）
     *
     * @return 未结算订单列表
     */
    List<DriverVehicleOrder> selectUnsettledOrders();

    /**
     * 查询用户最新的一笔订单
     */
    DriverLatestOrderResponse selectLatestOrderByDriverId(@Param("driverId") Long driverId);

    /**
     * 根据车牌号查询最后一笔订单
     */
    DriverLatestOrderResponse selectLastOrderByLicensePlate(@Param("licensePlate") String licensePlate);

    /**
     * 查询司机在指定日期范围的每日现金汇总
     *
     * @param driverId 司机ID
     * @param date     开始时间
     * @return 每日汇总列表，包含date, totalPosAmount, totalCashAmount
     */
    BigDecimal selectDailyPosAndCashSummaryByDriverId(@Param("driverId") Long driverId, @Param("date") String date);


    /**
     * 获取上个月订单数
     *
     * @param driverId
     * @return
     */
    Integer lastMonthOrderCount(@Param("driverId") Long driverId);

    /**
     * 获取当月出勤天数（班数）
     *
     * @param driverId 司机ID
     * @return 当月出勤天数
     */
    Integer currentMonthOrderCount(@Param("driverId") Long driverId);

    /**
     * 后台管理分页查询订单列表（含司机用户名和车牌号）
     *
     * @param page    分页参数
     * @param pageDTO 查询条件
     * @return 分页订单列表（含关联信息）
     */
    IPage<AdminOrderResponse> selectAdminOrderPageList(Page<?> page, @Param("pageDTO") OrderPageParamDTO pageDTO);

    /**
     * 根据取车时间范围查询订单列表（含司机手机号和车牌号）
     *
     * @param startPickupTime 开始取车时间
     * @param endPickupTime   结束取车时间
     * @param vehicleId       车辆ID（可选）
     * @return 订单列表
     */
    List<Map<String, Object>> selectOrdersByPickupTimeRange(@Param("startPickupTime") LocalDateTime startPickupTime,
                                                        @Param("endPickupTime") LocalDateTime endPickupTime,
                                                        @Param("vehicleId") Long vehicleId);

    /**
     * 数据看板：按日期范围统计订单数据
     */
    Map<String, Object> selectOrderStatsByDateRange(@Param("startDate") String startDate, @Param("endDate") String endDate);

    /**
     * 数据看板：订单总计
     */
    Map<String, Object> selectOrderStatsTotal();

    /**
     * 数据看板：按日期统计活跃司机数
     */
    Long selectActiveDriverCountByDateRange(@Param("startDate") String startDate, @Param("endDate") String endDate);

    /**
     * 检查司机在该时间区间内是否有重叠订单
     */
    List<DriverVehicleOrder> selectOverlappingOrders(@Param("driverId") Long driverId,
                                                     @Param("actualPickupTime") LocalDateTime actualPickupTime,
                                                     @Param("actualReturnTime") LocalDateTime actualReturnTime);

    /**
     * 根据车牌号模糊查询车辆列表
     */
    List<Map<String, Object>> selectVehiclesByLicensePlate(@Param("licensePlate") String licensePlate);

}
