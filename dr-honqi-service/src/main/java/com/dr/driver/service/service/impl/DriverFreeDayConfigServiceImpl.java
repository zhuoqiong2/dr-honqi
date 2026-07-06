package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dr.driver.service.entity.DriverFreeDayConfig;
import com.dr.driver.service.entity.DriverFreeDayPurchase;
import com.dr.driver.service.mapper.DriverFreeDayConfigMapper;
import com.dr.driver.service.mapper.DriverFreeDayPurchaseMapper;
import com.dr.driver.service.service.DriverFreeDayConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 免租兑换配置Service实现
 */
@Service
@RequiredArgsConstructor
public class DriverFreeDayConfigServiceImpl implements DriverFreeDayConfigService {

    private final DriverFreeDayConfigMapper driverFreeDayConfigMapper;
    private final DriverFreeDayPurchaseMapper driverFreeDayPurchaseMapper;

    @Override
    public List<DriverFreeDayConfig> getActiveConfigs() {
        LambdaQueryWrapper<DriverFreeDayConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DriverFreeDayConfig::getStatus, 1)
                .orderByAsc(DriverFreeDayConfig::getDayLevel);
        return driverFreeDayConfigMapper.selectList(wrapper);
    }

    @Override
    public DriverFreeDayConfig getByLevel(Integer dayLevel) {
        LambdaQueryWrapper<DriverFreeDayConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DriverFreeDayConfig::getDayLevel, dayLevel)
                .eq(DriverFreeDayConfig::getStatus, 1);
        return driverFreeDayConfigMapper.selectOne(wrapper);
    }
}