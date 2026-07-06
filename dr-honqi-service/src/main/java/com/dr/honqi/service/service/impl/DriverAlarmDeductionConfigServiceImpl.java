package com.dr.honqi.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.honqi.service.entity.DriverAlarmDeductionConfig;
import com.dr.honqi.service.mapper.DriverAlarmDeductionConfigMapper;
import com.dr.honqi.service.service.DriverAlarmDeductionConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 报警扣分配置服务实现
 */
@Service
@RequiredArgsConstructor
public class DriverAlarmDeductionConfigServiceImpl extends ServiceImpl<DriverAlarmDeductionConfigMapper, DriverAlarmDeductionConfig> implements DriverAlarmDeductionConfigService {

    @Override
    public List<DriverAlarmDeductionConfig> getActiveConfigs() {
        return lambdaQuery()
                .eq(DriverAlarmDeductionConfig::getIsActive, 1)
                .list();
    }

    @Override
    public DriverAlarmDeductionConfig getConfigByAlarmType(String alarmType) {
        return lambdaQuery()
                .eq(DriverAlarmDeductionConfig::getAlarmType, alarmType)
                .eq(DriverAlarmDeductionConfig::getIsActive, 1)
                .one();
    }
}