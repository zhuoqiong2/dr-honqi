package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.DriverVehicleOrderAlarmDetail;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface DriverVehicleOrderAlarmDetailMapper extends BaseMapper<DriverVehicleOrderAlarmDetail> {

    /**
     * 批量插入报警记录
     *
     * @param alarms 报警记录列表
     * @return 插入成功的条数
     */
    int batchInsertAlarms(List<DriverVehicleOrderAlarmDetail> alarms);

    /**
     * 根据条件查询报警记录
     *
     * @param params 查询参数
     * @return 报警记录列表
     */
    List<Map<String, Object>> selectAlarmsByCondition(Map<String, Object> params);

    /**
     * 统计司机指定月份的报警次数（按报警类型分组）
     *
     * @param driverId  司机ID
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 各报警类型的次数统计
     */
    List<Map<String, Object>> selectAlarmCountByDriverAndMonth(@Param("driverId") Long driverId,
                                                               @Param("startTime") String startTime,
                                                               @Param("endTime") String endTime);

    /**
     * 统计司机指定日期的抽烟报警次数
     *
     * @param driverId  司机ID
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 抽烟报警次数
     */
    Integer countSmokeAlarmByDriverAndDate(@Param("driverId") Long driverId,
                                           @Param("startTime") LocalDateTime startTime,
                                           @Param("endTime") LocalDateTime endTime);

    /**
     * 统计司机指定日期范围的报警次数（按报警类型分组）
     *
     * @param driverId  司机ID
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 各报警类型的次数统计
     */
    List<Map<String, Object>> selectAlarmCountByDriverAndDateRange(@Param("driverId") Long driverId,
                                                                   @Param("startTime") LocalDateTime startTime,
                                                                   @Param("endTime") LocalDateTime endTime);
}