package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.DriverAttendanceScoreRule;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;

/**
 * 出勤活跃度评分规则表 Mapper
 */
public interface DriverAttendanceScoreRuleMapper extends BaseMapper<DriverAttendanceScoreRule> {


    Integer getAttendanceSore(@Param("orderCount") Integer orderCount);
}
