package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.DriverQualityScoreSummary;
import org.apache.ibatis.annotations.Param;

/**
 * 素质评分综合表 Mapper
 */
public interface DriverQualityScoreSummaryMapper extends BaseMapper<DriverQualityScoreSummary> {

    /**
     * 原子插入或更新质素评分汇总（使用INSERT ON DUPLICATE KEY UPDATE）
     */
    int atomicSaveOrUpdate(@Param("summary") DriverQualityScoreSummary summary);

}
