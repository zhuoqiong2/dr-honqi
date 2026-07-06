package com.dr.driver.service.service.impl;

import com.dr.driver.service.calculator.AccidentImpactCalculator;
import com.dr.driver.service.dto.AccidentImpactCalculationData;
import com.dr.driver.service.dto.AccidentImpactCalculationResult;
import com.dr.driver.service.service.AccidentImpactService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * 降级影响计算服务实现
 * 封装事故对评分与RWB影响计算核心公式
 */
@Slf4j
@Service
public class AccidentImpactServiceImpl implements AccidentImpactService {

    @Override
    public AccidentImpactCalculationResult calculateAccidentImpact(AccidentImpactCalculationData calculationData) {
        try {
            // 计算事故对总评分的影响
            BigDecimal accidentImpactOnScore = AccidentImpactCalculator.calculateAccidentImpactOnScore(
                    calculationData.getAccidentDeduction());

            // 计算调整后总评分
            BigDecimal adjustedTotalScore = AccidentImpactCalculator.calculateAdjustedTotalScore(
                    calculationData.getOriginalEstimatedScore(),
                    accidentImpactOnScore);

            // 计算RWB产出差异
            int rwbOutputDiff = AccidentImpactCalculator.calculateRwbOutputDiff(
                    calculationData.getEstimatedRwbAfterAccident(),
                    calculationData.getEstimatedRwbWithoutAccident());

            // 计算RWB产出下降比例
            BigDecimal rwbOutputDeclineRatio = AccidentImpactCalculator.calculateRwbOutputDeclineRatio(
                    rwbOutputDiff,
                    calculationData.getEstimatedRwbWithoutAccident());

            // 创建并返回结果
            AccidentImpactCalculationResult result = new AccidentImpactCalculationResult();
            result.setAccidentImpactOnScore(accidentImpactOnScore);
            result.setAdjustedTotalScore(adjustedTotalScore);
            result.setRwbOutputDiff(rwbOutputDiff);
            result.setRwbOutputDeclineRatio(rwbOutputDeclineRatio);

            return result;
        } catch (Exception e) {
            log.error("计算降级影响失败", e);
            throw e;
        }
    }

}
