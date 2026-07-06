package com.dr.driver.service.service;

import java.util.Map;

/**
 * RWB兑换优惠券服务接口
 * 负责将司机的RWB余额按照配置的比例兑换为电量优惠券
 */
public interface DriverRwbExchangeService {

    /**
     * 执行RWB兑换优惠券任务
     * 遍历所有司机，检查RWB余额是否超过门槛
     * 超过门槛的按照配置的比例兑换为电量优惠券
     *
     * @return 执行结果，包含success、totalDrivers、successCount、failCount、skipCount等
     */
    Map<String, Object> exchangeRwbToCoupon();
}
