package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.AppVersion;
import org.apache.ibatis.annotations.Mapper;

/**
 * App版本管理Mapper
 */
@Mapper
public interface AppVersionMapper extends BaseMapper<AppVersion> {
}
