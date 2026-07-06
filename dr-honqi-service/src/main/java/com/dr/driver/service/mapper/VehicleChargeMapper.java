package com.dr.driver.service.mapper;

import com.dr.driver.service.entity.VehicleCharge;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.dr.driver.common.common.dto.VehicleChargePageParamDTO;

/**
 * <p>
 * 车辆充电记录表 Mapper 接口
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
public interface VehicleChargeMapper extends BaseMapper<VehicleCharge> {

    /**
     * 根据司机ID和时间范围查询充电/换电记录数量（通过子查询关联订单表）
     * @param driverId 司机ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 充电记录数量
     */
    Integer countByDriverIdAndTimeRange(@Param("driverId") Long driverId,
                                        @Param("startTime") LocalDateTime startTime,
                                        @Param("endTime") LocalDateTime endTime);

    /**
     * 根据orderId查询是否存在
     * @param orderId 订单号
     * @return 记录数
     */
    int countByOrderId(@Param("orderId") String orderId);

    /**
     * 根据司机ID、时间和类型查询充电/换电记录数量
     * @param driverId 司机ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param type 类型：1-充电 2-换电
     * @return 记录数量
     */
    Integer countByDriverIdAndTimeRangeAndType(@Param("driverId") Long driverId,
                                               @Param("startTime") LocalDateTime startTime,
                                               @Param("endTime") LocalDateTime endTime,
                                               @Param("type") Integer type);

    /**
     * 根据司机ID、时间和类型查询充电/换电总金额
     * @param driverId 司机ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param type 类型：1-充电 2-换电
     * @return 总金额
     */
    java.math.BigDecimal sumFeeByDriverIdAndTimeRangeAndType(@Param("driverId") Long driverId,
                                                              @Param("startTime") LocalDateTime startTime,
                                                              @Param("endTime") LocalDateTime endTime,
                                                              @Param("type") Integer type);

    /**
     * 统计司机的累计换电次数（type=2表示换电）
     * @param driverId 司机ID
     * @return 累计换电次数
     */
    int countTotalPowerSwapByDriverId(Long driverId);

    /**
     * 统计司机指定时间范围的换电次数
     * @param driverId 司机ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 换电次数
     */
    int countPowerSwapByDriverIdAndTimeRange(@Param("driverId") Long driverId,
                                             @Param("startTime") LocalDateTime startTime,
                                             @Param("endTime") LocalDateTime endTime);

    /**
     * 统计司机指定时间范围的充电次数
     * @param driverId 司机ID
     * @param month 月份(YYYYMM)
     * @return 月度换电次数
     */
    int countPowerSwapByDriverIdAndMonth(Long driverId, String month);

    /**
     * 统计司机的累计充电次数（type=1表示充电）
     * @param driverId 司机ID
     * @return 累计充电次数
     */
    int countTotalChargingByDriverId(Long driverId);

    /**
     * 统计司机指定时间范围的充电次数
     * @param driverId 司机ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 充电次数
     */
    int countTotalChargingByDriverIdAndTimeRange(@Param("driverId") Long driverId,
                                     @Param("startTime") LocalDateTime startTime,
                                     @Param("endTime") LocalDateTime endTime);

    /**
     * 检查指定日期范围是否有充电记录
     * @param driverId 司机ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 是否有充电记录
     */
    boolean hasChargingByDriverIdAndDateRange(Long driverId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 批量检查多个司机指定日期范围是否有充电记录
     * @param driverIds 司机ID列表
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return Map<司机ID, 是否有充电>
     */
    Map<Long, Boolean> batchHasChargingByDriverIdsAndDateRange(@Param("driverIds") List<Long> driverIds, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    /**
     * 获取司机指定日期范围的充换电统计数据
     * @param driverId 司机ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 统计数据Map，包含powerSwapCount(换电次数), chargingCount(充电次数)
     */
    Map<String, Object> selectDailyChargeStatsByDriverId(@Param("driverId") Long driverId, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    /**
     * 批量查询指定月份范围的换电次数（按月分组）
     * @param driverId 司机ID
     * @param startMonth 开始月份(YYYYMM)
     * @param endMonth 结束月份(YYYYMM)
     * @return List<Map> 包含month和swapCount
     */
    List<Map<String, Object>> countPowerSwapByDriverIdAndMonthRange(@Param("driverId") Long driverId, @Param("startMonth") String startMonth, @Param("endMonth") String endMonth);

    /**
     * 批量查询指定日期范围的充换电统计数据（按天分组）
     * @param driverId 司机ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return List<Map> 包含chargeTime, type, count
     */
    List<Map<String, Object>> selectDailyChargeStatsByDriverIdAndDateRange(@Param("driverId") Long driverId, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    /**
     * 根据条件查询车辆充电记录列表（用于导出）
     * @param driverId 司机ID
     * @param type 类型：1-充电 2-换电
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 车辆充电记录列表
     */
    List<VehicleCharge> selectListByConditions(@Param("driverId") Long driverId, @Param("type") Integer type, @Param("startTime") String startTime, @Param("endTime") String endTime);

    /**
     * 根据charge_date范围查询换电数据
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 换电数据列表
     */
    List<VehicleCharge> selectListByChargeDateRange(@Param("startDate") String startDate, @Param("endDate") String endDate);

    /**
     * 分页查询车辆充电记录列表
     * @param param 查询参数
     * @param offset 偏移量
     * @param limit 每页大小
     * @return 分页结果
     */
    List<Map<String, Object>> selectPageList(@Param("param") VehicleChargePageParamDTO param, @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 查询车辆充电记录总数
     * @param param 查询参数
     * @return 总数
     */
    long selectCount(@Param("param") VehicleChargePageParamDTO param);

    /**
     * 批量查询指定日期范围每天的纯换电标记（优化按天计算成就）
     * @param driverId 司机ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return List<Map> 包含chargeDate(日期), hasSwap, hasCharge
     */
    List<Map<String, Object>> selectDailyPureSwapByDriverIdAndDateRange(@Param("driverId") Long driverId, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    /**
     * 统计司机指定日期范围内换电的天数
     * @param driverId 司机ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 换电天数
     */
    int countSwapDaysByDriverIdAndDateRange(@Param("driverId") Long driverId, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);



    List<LocalDate> selectPureSwapDates(@Param("driverId") Long driverId, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);


    /**
     * 上个月换电次数 = 2
     * @param driverId
     * @return
     */
    Integer selectMonthlyBatterySwappingTotal(@Param("driverId") Long driverId);

    /**
     * 上个月充电次数 = 1
     * @param driverId
     * @return
     */
    Integer selectMonthlyChargingTotal(@Param("driverId") Long driverId);

    /**
     * 数据看板：按日期范围统计充电换电数据
     */
    Map<String, Object> selectChargingStatsByDateRange(@Param("startDate") String startDate, @Param("endDate") String endDate);

    /**
     * 数据看板：充电换电总计
     */
    Map<String, Object> selectChargingStatsTotal();
}
