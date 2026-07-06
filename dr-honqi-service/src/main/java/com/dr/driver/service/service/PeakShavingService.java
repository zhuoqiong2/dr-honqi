package com.dr.driver.service.service;

import com.dr.driver.service.dto.PeakShavingCalculationData;
import com.dr.driver.service.dto.PeakShavingCalculationResult;

/**
 * 离峰换电策略效益计算服务接口
 * 封装离峰换电策略效益计算核心公式
 */
public interface PeakShavingService {

    /**
     * 计算离峰换电策略效益
     * 包含换电站使用得分差异和年度RWB效益差异的全量计算
     * @param calculationData 离峰换电策略效益计算数据
     * @return 离峰换电策略效益计算结果
     */
    PeakShavingCalculationResult calculatePeakShavingBenefit(PeakShavingCalculationData calculationData);

}
