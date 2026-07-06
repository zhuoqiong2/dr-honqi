package com.dr.driver.service.service;

import com.dr.driver.service.entity.DriverRwbCalcRuleConfig;

import java.util.List;

/**
 * RWB结算 App 端服务
 */
public interface AppRwbService {

    /**
     * 根据规则ID查询RWB配置规则
     *
     * @param ruleId RWB规则ID
     * @return 配置规则
     */
    DriverRwbCalcRuleConfig getRuleConfig(Integer ruleId);

    /**
     * 获取所有启用的RWB配置规则
     *
     * @return 配置规则列表
     */
    List<DriverRwbCalcRuleConfig> getAllRuleConfigs();

}
