package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.DriverFreeDayConfig;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 免租兑换配置Mapper
 */
@Mapper
public interface DriverFreeDayConfigMapper extends BaseMapper<DriverFreeDayConfig> {

    /**
     * 查询启用的配置列表
     */
    List<DriverFreeDayConfig> selectActiveList();

    /**
     * 根据等级查询配置
     */
    DriverFreeDayConfig selectByLevel(Integer dayLevel);

    /**
     * 根据ID查询配置
     */
    DriverFreeDayConfig selectById(Long id);
}