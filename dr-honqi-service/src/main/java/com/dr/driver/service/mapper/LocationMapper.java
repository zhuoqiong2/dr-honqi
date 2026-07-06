package com.dr.driver.service.mapper;

import com.dr.driver.service.entity.Location;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 地点信息表 Mapper 接口
 */
public interface LocationMapper extends BaseMapper<Location> {

    /**
     * 查询所有启用的地点
     */
    List<Location> selectActiveLocations();

    /**
     * 根据类型查询地点
     */
    List<Location> selectByType(@Param("type") Integer type);
}