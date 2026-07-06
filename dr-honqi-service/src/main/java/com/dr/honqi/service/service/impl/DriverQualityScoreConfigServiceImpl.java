package com.dr.honqi.service.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.honqi.service.entity.DriverQualityScoreConfig;
import com.dr.honqi.service.mapper.DriverQualityScoreConfigMapper;
import com.dr.honqi.service.service.DriverQualityScoreConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 质素评分维度配置表 Service 实现
 */
@Service
@RequiredArgsConstructor
public class DriverQualityScoreConfigServiceImpl extends ServiceImpl<DriverQualityScoreConfigMapper, DriverQualityScoreConfig> implements DriverQualityScoreConfigService {

    private final DriverQualityScoreConfigMapper driverQualityScoreConfigMapper;
}
