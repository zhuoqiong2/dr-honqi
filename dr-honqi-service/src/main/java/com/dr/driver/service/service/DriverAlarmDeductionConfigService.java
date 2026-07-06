package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.DriverAlarmDeductionConfig;

import java.util.List;

/**
 * 报警扣分配置服务接口
 */
public interface DriverAlarmDeductionConfigService extends IService<DriverAlarmDeductionConfig> {

    /**
     * 获取所有启用的扣分配置
     * @return 启用的扣分配置列表
     */
    List<DriverAlarmDeductionConfig> getActiveConfigs();

    /**
     * 根据报警类型获取扣分配置
     * @param alarmType 报警类型编码
     * @return 扣分配置
     */
    DriverAlarmDeductionConfig getConfigByAlarmType(String alarmType);
}