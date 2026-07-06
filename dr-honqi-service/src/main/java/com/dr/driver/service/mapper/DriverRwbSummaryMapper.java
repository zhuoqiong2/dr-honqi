package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.common.common.dto.response.app.DriverMonthlyStatsResponse;
import com.dr.driver.common.common.dto.response.app.DriverTodayStatsResponse;
import com.dr.driver.service.entity.DriverRwbSummary;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * RWB综合表 Mapper
 */
public interface DriverRwbSummaryMapper extends BaseMapper<DriverRwbSummary> {

    /**
     * 原子插入或更新RWB汇总（使用INSERT ON DUPLICATE KEY UPDATE）
     */
    int atomicSaveOrUpdate(@Param("summary") DriverRwbSummary summary);

    /**
     * 原子占坑：只有synced_rwb_balance为0或NULL时才更新成功
     * @return 受影响的行数，1表示成功占坑，0表示已被占坑
     */
    int claimSettlement(@Param("driverId") Long driverId, @Param("calculateDate") String calculateDate, @Param("syncedRwbBalance") java.math.BigDecimal syncedRwbBalance);

    /**
     * 根据司机ID和计算日期查询RWB汇总
     * @param driverId 司机ID
     * @param calculateDate 计算日期
     * @return RWB汇总
     */
    DriverRwbSummary selectByDriverIdAndDate(@Param("driverId") Long driverId, @Param("calculateDate") String calculateDate);

    List<DriverMonthlyStatsResponse> twoMonthlyStats(@Param("driverId") Long driverId);

    List<DriverTodayStatsResponse> toDayStats(@Param("driverId") Long driverId);

    /**
     * 原子插入占位记录（如果不存在）
     * 只有在记录不存在时才能插入成功，用于防止并发重复插入
     * @return 1表示插入成功，0表示记录已存在
     */
    int atomicInsertIfNotExists(@Param("summary") DriverRwbSummary summary);

    /**
     * 查询RWB综合列表（关联素质评分，用于导出）
     */
    List<Map<String, Object>> selectListForExport(@Param("startDate") String startDate, @Param("endDate") String endDate, @Param("driverName") String driverName, @Param("excludeUsernames") List<String> excludeUsernames);

    /**
     * 查询RWB综合分页列表（关联素质评分）
     */
    List<Map<String, Object>> selectPageList(@Param("startDate") String startDate, @Param("endDate") String endDate, @Param("driverName") String driverName, @Param("excludeUsernames") List<String> excludeUsernames, @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 查询RWB综合分页列表（返回实体）
     */
    List<DriverRwbSummary> selectPageListEntity(@Param("startDate") String startDate, @Param("endDate") String endDate, @Param("driverName") String driverName, @Param("excludeUsernames") List<String> excludeUsernames, @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 查询RWB综合总数（关联素质评分）
     */
    long selectCount(@Param("startDate") String startDate, @Param("endDate") String endDate, @Param("driverName") String driverName, @Param("excludeUsernames") List<String> excludeUsernames);

    /**
     * 数据看板：按日期范围统计RWB数据
     */
    Map<String, Object> selectRwbStatsByDateRange(@Param("startDate") String startDate, @Param("endDate") String endDate);

    /**
     * 数据看板：RWB总计
     */
    Map<String, Object> selectRwbStatsTotal();
}