package com.dr.driver.service.mapper;

import com.dr.driver.service.entity.DriverUser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 司机信息表 Mapper 接口
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-13
 */
public interface DriverUserMapper extends BaseMapper<DriverUser> {

    /**
     * 原子递增RWB余额
     * @param driverId 司机ID
     * @param amount 增量（正数增加，负数扣减）
     * @return 受影响的行数
     */
    int incrementRwbBalance(@Param("driverId") Long driverId, @Param("amount") Integer amount);

    /**
     * 原子递增RWB累计使用量
     * @param driverId 司机ID
     * @param amount 增量
     * @return 受影响的行数
     */
    int incrementRwbUsedBalance(@Param("driverId") Long driverId, @Param("amount") Integer amount);

    /**
     * 查询账号状态正常的
     * @return
     */
    List<DriverUser> getUserAccountStatusList();

    /**
     * 批量统计新增司机数量
     * @param todayStart 今日开始时间
     * @param todayEnd 今日结束时间
     * @param yesterdayStart 昨日开始时间
     * @param yesterdayEnd 昨日结束时间
     * @param dayBeforeYesterdayStart 前天开始时间
     * @param dayBeforeYesterdayEnd 前天结束时间
     * @param firstDayOfMonthStart 本月第一天开始时间
     * @param firstDayOfMonthEnd 本月第一天结束时间
     * @return 统计结果
     */
    Map<String, Long> countNewDriversByDateRanges(
            @Param("todayStart") LocalDateTime todayStart,
            @Param("todayEnd") LocalDateTime todayEnd,
            @Param("yesterdayStart") LocalDateTime yesterdayStart,
            @Param("yesterdayEnd") LocalDateTime yesterdayEnd,
            @Param("dayBeforeYesterdayStart") LocalDateTime dayBeforeYesterdayStart,
            @Param("dayBeforeYesterdayEnd") LocalDateTime dayBeforeYesterdayEnd,
            @Param("firstDayOfMonthStart") LocalDateTime firstDayOfMonthStart,
            @Param("firstDayOfMonthEnd") LocalDateTime firstDayOfMonthEnd
    );


}
