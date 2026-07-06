package com.dr.driver.service.service;

import com.dr.driver.service.dto.AccidentImpactCalculationData;
import com.dr.driver.service.dto.AccidentImpactCalculationResult;

/**
 * 降级影响计算服务接口
 * 封装事故对评分与RWB影响计算核心公式
 */
public interface AccidentImpactService {

    /**
     * 计算降级影响
     * 包含事故对评分和RWB产出的全量计算
     * @param calculationData 降级影响计算数据
     * @return 降级影响计算结果
     */
    AccidentImpactCalculationResult calculateAccidentImpact(AccidentImpactCalculationData calculationData);

}
