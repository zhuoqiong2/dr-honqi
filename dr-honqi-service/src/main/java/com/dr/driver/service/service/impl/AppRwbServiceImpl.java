package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.dr.driver.service.entity.DriverRwbCalcRuleConfig;
import com.dr.driver.service.service.AppRwbService;
import com.dr.driver.service.service.DriverRwbCalcRuleConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * RWB结算 App 端服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppRwbServiceImpl implements AppRwbService {

    private final DriverRwbCalcRuleConfigService driverRwbCalcRuleConfigService;

    @Override
    public DriverRwbCalcRuleConfig getRuleConfig(Integer ruleId) {
        try {
            return driverRwbCalcRuleConfigService.getById(ruleId);
        } catch (Exception e) {
            log.error("根据规则ID查询RWB配置规则失败", e);
            throw e;
        }
    }

    @Override
    public List<DriverRwbCalcRuleConfig> getAllRuleConfigs() {
        try {
            QueryWrapper<DriverRwbCalcRuleConfig> wrapper = new QueryWrapper<>();
            wrapper.eq("is_active", 1);
            wrapper.orderByDesc("create_time");
            return driverRwbCalcRuleConfigService.list(wrapper);
        } catch (Exception e) {
            log.error("获取所有启用的RWB配置规则失败", e);
            throw e;
        }
    }

}