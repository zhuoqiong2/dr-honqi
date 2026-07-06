package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.DriverRwbExchangeRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Mapper
public interface DriverRwbExchangeRecordMapper extends BaseMapper<DriverRwbExchangeRecord> {

    /**
     * 查询今日使用的RWB数量
     */
    BigDecimal selectTodayUsedRwb(@Param("driverId") Long driverId,
                                   @Param("startTime") LocalDateTime startTime,
                                   @Param("endTime") LocalDateTime endTime);

    /**
     * 查询今日兑换次数
     */
    Integer selectTodayExchangeCount(@Param("driverId") Long driverId,
                                  @Param("startTime") LocalDateTime startTime,
                                  @Param("endTime") LocalDateTime endTime);

    /**
     * 查询当月使用的RWB数量
     */
    BigDecimal selectMonthlyUsedRwb(@Param("driverId") Long driverId,
                                    @Param("month") String month);

    /**
     * 查询当月兑换的电量度数
     */
    BigDecimal selectMonthlyExchangedKwh(@Param("driverId") Long driverId,
                                          @Param("month") String month);
}
