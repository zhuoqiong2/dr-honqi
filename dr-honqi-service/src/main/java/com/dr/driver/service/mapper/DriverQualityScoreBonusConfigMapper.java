package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.DriverQualityScoreBonusConfig;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface DriverQualityScoreBonusConfigMapper extends BaseMapper<DriverQualityScoreBonusConfig> {

    /**
     * 根据维度名称获取加分配置
     */
    List<DriverQualityScoreBonusConfig> selectByDimensionName(String dimensionName);

    /**
     * 获取所有启用的加分配置
     */
    List<DriverQualityScoreBonusConfig> selectActiveConfigs();
}
