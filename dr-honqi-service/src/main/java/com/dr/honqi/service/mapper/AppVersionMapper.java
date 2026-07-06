package com.dr.honqi.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.honqi.service.entity.AppVersion;
import org.apache.ibatis.annotations.Mapper;

/**
 * App版本管理Mapper
 */
@Mapper
public interface AppVersionMapper extends BaseMapper<AppVersion> {
}
