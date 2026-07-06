package com.dr.driver.service.service;

import com.dr.driver.service.dto.RwbCalculationData;
import com.dr.driver.service.dto.RwbCalculationResult;

/**
 * RWB计算服务接口
 * 封装RWB产出计算核心公式
 */
public interface RwbService {

    /**
     * 计算RWB产出
     * 包含基础挖矿、换电奖励、成就奖励的全量计算
     * @param calculationData RWB计算数据
     * @return RWB计算结果
     */
    RwbCalculationResult calculateRwb(RwbCalculationData calculationData);

}
