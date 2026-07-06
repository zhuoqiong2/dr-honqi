package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.driver.common.common.dto.DriverQualityScoreMonthlyDTO;
import com.dr.driver.service.entity.DriverQualityScoreMonthly;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 司机月度素质评分 Mapper
 */
@Mapper
public interface DriverQualityScoreMonthlyMapper extends BaseMapper<DriverQualityScoreMonthly> {

    /**
     * 分页查询月度素质评分（连表查询司机用户名）
     */
    Page<DriverQualityScoreMonthlyDTO> selectPageWithDriver(Page<DriverQualityScoreMonthlyDTO> page,
                                                       @Param("scoreMonth") String scoreMonth,
                                                       @Param("driverName") String driverName);

    /**
     * 查询司机指定月份的安全驾驶评分（从每日汇总统计）
     * @param driverId 司机ID
     * @param scoreMonth 评分月份
     * @return 分数
     */
    @Select("SELECT COALESCE(AVG(safe_driving_score), 0) FROM driver_quality_score_summary " +
            "WHERE driver_id = #{driverId} AND score_month = #{scoreMonth}")
    Integer getAvgSafeDrivingScore(@Param("driverId") Long driverId, @Param("scoreMonth") String scoreMonth);

    /**
     * 查询司机指定月份的车厢环境评分
     */
    @Select("SELECT COALESCE(AVG(car_environment_score), 0) FROM driver_quality_score_summary " +
            "WHERE driver_id = #{driverId} AND score_month = #{scoreMonth}")
    Integer getAvgCarEnvironmentScore(@Param("driverId") Long driverId, @Param("scoreMonth") String scoreMonth);

    /**
     * 查询司机指定月份的换电站使用评分
     */
    @Select("SELECT COALESCE(AVG(power_station_score), 0) FROM driver_quality_score_summary " +
            "WHERE driver_id = #{driverId} AND score_month = #{scoreMonth}")
    Integer getAvgPowerStationScore(@Param("driverId") Long driverId, @Param("scoreMonth") String scoreMonth);

    /**
     * 查询司机指定月份的出勤活跃度评分
     */
    @Select("SELECT COALESCE(AVG(attendance_activity_score), 0) FROM driver_quality_score_summary " +
            "WHERE driver_id = #{driverId} AND score_month = #{scoreMonth}")
    Integer getAvgAttendanceActivityScore(@Param("driverId") Long driverId, @Param("scoreMonth") String scoreMonth);

    /**
     * 查询司机指定月份的出勤班数
     */
    @Select("SELECT COALESCE(SUM(attendance_shifts), 0) FROM driver_quality_score_summary " +
            "WHERE driver_id = #{driverId} AND score_month = #{scoreMonth}")
    Integer getTotalAttendanceShifts(@Param("driverId") Long driverId, @Param("scoreMonth") String scoreMonth);
}