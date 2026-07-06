package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.DriverRwbCalcRuleConfig;

/**
 * RWB计算规则配置表 Service
 */
public interface DriverRwbCalcRuleConfigService extends IService<DriverRwbCalcRuleConfig> {

    /**
     * 获取当前生效的RWB计算规则配置
     * @return 当前生效的规则配置
     */
    DriverRwbCalcRuleConfig getActiveRule();

}
