package com.dr.driver.service.service.impl;

import com.dr.driver.service.calculator.DriverLevelEvaluationCalculator;
import com.dr.driver.service.dto.EvaluationData;
import com.dr.driver.service.dto.MaintenanceEvaluationResult;
import com.dr.driver.service.dto.PromotionEvaluationResult;
import com.dr.driver.service.entity.DriverLevelConfig;
import com.dr.driver.service.service.DriverLevelEvaluationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 司机等级评估服务实现
 * 封装晋升评估核心公式
 */
@Slf4j
@Service
public class DriverLevelEvaluationServiceImpl implements DriverLevelEvaluationService {

    @Override
    public PromotionEvaluationResult evaluatePromotion(EvaluationData currentData, DriverLevelConfig levelConfig) {
        PromotionEvaluationResult result = new PromotionEvaluationResult();
        Map<String, String> conditionResults = new HashMap<>();

        // 评估各条件 (使用 cumulativeMileage, cumulativePosAmount, minQualityScore, minMonthlyShifts)
        boolean mileageEligible = DriverLevelEvaluationCalculator.evaluateMileage(currentData.getActualMileage(), levelConfig.getCumulativeMileage());
        boolean posAmountEligible = DriverLevelEvaluationCalculator.evaluatePosAmount(currentData.getActualPosAmount(), levelConfig.getCumulativePosAmount().intValue());
        boolean qualityScoreEligible = DriverLevelEvaluationCalculator.evaluateQualityScore(currentData.getActualQualityScore(), levelConfig.getMinQualityScore());
        boolean monthlyShiftsEligible = DriverLevelEvaluationCalculator.evaluateMonthlyShifts(currentData.getActualMonthlyShifts(), levelConfig.getMinMonthlyShifts());

        // 记录各条件结果
        conditionResults.put("里程", mileageEligible ? "✓ 达成" : "✗ 未达");
        conditionResults.put("POS交易金额", posAmountEligible ? "✓ 达成" : "✗ 未达");
        conditionResults.put("素质评分", qualityScoreEligible ? "✓ 达成" : "✗ 未达");
        conditionResults.put("月活跃更数", monthlyShiftsEligible ? "✓ 达成" : "✗ 未达");

        // 判断是否所有条件都达标
        boolean allEligible = mileageEligible && posAmountEligible && qualityScoreEligible && monthlyShiftsEligible;

        // 设置评估结果
        result.setEligible(allEligible);
        result.setStatus(allEligible ? "✓ 达成" : "✗ 未达");
        result.setConditionResults(conditionResults);

        // 计算预计达标时间
        if (!allEligible) {
            int estimatedMonths = DriverLevelEvaluationCalculator.calculateEstimatedMonths(currentData, levelConfig);
            result.setEstimatedTime("预计" + estimatedMonths + "个月后可晋升 Tier " + levelConfig.getLevel());
        }

        return result;
    }

    @Override
    public MaintenanceEvaluationResult evaluateMaintenance(EvaluationData currentData, DriverLevelConfig levelConfig) {
        MaintenanceEvaluationResult result = new MaintenanceEvaluationResult();
        Map<String, String> conditionResults = new HashMap<>();

        // 评估各维持条件 (使用 minQualityScore, minMonthlyShifts 作为维持条件)
        boolean qualityScoreEligible = DriverLevelEvaluationCalculator.evaluateQualityScore(currentData.getActualQualityScore(), levelConfig.getMinQualityScore());
        boolean monthlyShiftsEligible = DriverLevelEvaluationCalculator.evaluateMonthlyShifts(currentData.getActualMonthlyShifts(), levelConfig.getMinMonthlyShifts());
        boolean posAmountEligible = DriverLevelEvaluationCalculator.evaluatePosAmount(currentData.getActualPosAmount(), levelConfig.getCumulativePosAmount().intValue() / 12); // 简化：使用年度要求的1/12

        // 记录各条件结果
        conditionResults.put("素质评分", qualityScoreEligible ? "✓ 仍达标" : "✗ 需关注");
        conditionResults.put("月活跃更数", monthlyShiftsEligible ? "✓ 仍达标" : "✗ 需关注");
        conditionResults.put("POS交易金额", posAmountEligible ? "✓ 仍达标" : "✗ 需关注");

        // 判断是否所有条件都达标
        boolean allEligible = qualityScoreEligible && monthlyShiftsEligible && posAmountEligible;

        // 设置评估结果
        result.setMaintained(allEligible);
        result.setStatus(allEligible ? "✓ 仍达标" : "✗ 需关注");
        result.setConditionResults(conditionResults);

        return result;
    }

    @Override
    public int calculateEstimatedMonths(EvaluationData currentData, DriverLevelConfig levelConfig) {
        return DriverLevelEvaluationCalculator.calculateEstimatedMonths(currentData, levelConfig);
    }

}
