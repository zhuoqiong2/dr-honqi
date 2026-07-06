package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.entity.DriverRwbCalcRuleConfig;
import com.dr.driver.service.mapper.DriverRwbCalcRuleConfigMapper;
import com.dr.driver.service.service.DriverRwbCalcRuleConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * RWB计算规则配置表 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverRwbCalcRuleConfigServiceImpl extends ServiceImpl<DriverRwbCalcRuleConfigMapper, DriverRwbCalcRuleConfig> implements DriverRwbCalcRuleConfigService {

    private final DriverRwbCalcRuleConfigMapper driverRwbCalcRuleConfigMapper;

    @Override
    public DriverRwbCalcRuleConfig getActiveRule() {
        try {
            QueryWrapper<DriverRwbCalcRuleConfig> wrapper = new QueryWrapper<>();
            wrapper.eq("is_active", 1);
            wrapper.and(w -> w.isNull("effective_start_time")
                    .or().le("effective_start_time", LocalDateTime.now()));
            wrapper.and(w -> w.isNull("effective_end_time")
                    .or().ge("effective_end_time", LocalDateTime.now()));
            
            // 按创建时间倒序，取最新的一条
            wrapper.orderByDesc("create_time");
            
            return driverRwbCalcRuleConfigMapper.selectOne(wrapper);
        } catch (Exception e) {
            log.error("获取当前生效的RWB计算规则配置失败", e);
            return null;
        }
    }
}

