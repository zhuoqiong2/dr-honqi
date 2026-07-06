package com.dr.driver.service.service.impl;

import com.dr.driver.service.calculator.PeakShavingCalculator;
import com.dr.driver.service.dto.PeakShavingCalculationData;
import com.dr.driver.service.dto.PeakShavingCalculationResult;
import com.dr.driver.service.entity.DriverRwbCalcRuleConfig;
import com.dr.driver.service.service.DriverRwbCalcRuleConfigService;
import com.dr.driver.service.service.PeakShavingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * 离峰换电策略效益计算服务实现
 * 封装离峰换电策略效益计算核心公式
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PeakShavingServiceImpl implements PeakShavingService {

    private final DriverRwbCalcRuleConfigService driverRwbCalcRuleConfigService;

    @Override
    public PeakShavingCalculationResult calculatePeakShavingBenefit(PeakShavingCalculationData calculationData) {
        try {
            // 从数据库获取RWB计算规则配置
            DriverRwbCalcRuleConfig ruleConfig = getRuleConfig(calculationData.getRuleId());

            // 提取配置参数
            BigDecimal powerStationWeight = getPowerStationWeight();
            BigDecimal minRwbImprovementRate = getMinRwbImprovementRate();
            BigDecimal maxRwbImprovementRate = getMaxRwbImprovementRate();
            int monthsPerYear = getMonthsPerYear();

            // 计算换电站使用得分差异
            int powerStationScoreDiff = PeakShavingCalculator.calculatePowerStationScoreDiff(
                    calculationData.getPeakShavingScore(),
                    calculationData.getNormalScore());

            // 计算月总评分差异
            BigDecimal monthlyTotalScoreDiff = PeakShavingCalculator.calculateTotalScoreDiff(
                    powerStationScoreDiff,
                    powerStationWeight);

            // 计算年度总评分提升
            BigDecimal annualTotalScoreImprovement = PeakShavingCalculator.calculateAnnualTotalScoreImprovement(
                    monthlyTotalScoreDiff,
                    monthsPerYear);

            // 计算年度RWB产出差异比例
            BigDecimal annualRwbImprovementRate = PeakShavingCalculator.calculateAnnualRwbImprovementRate(
                    annualTotalScoreImprovement,
                    minRwbImprovementRate,
                    maxRwbImprovementRate);

            // 计算年度RWB产出差异
            int annualRwbDiff = PeakShavingCalculator.calculateAnnualRwbDiff(
                    calculationData.getAnnualBaseRwbOutput(),
                    annualRwbImprovementRate);

            // 创建并返回结果
            PeakShavingCalculationResult result = new PeakShavingCalculationResult();
            result.setPowerStationScoreDiff(powerStationScoreDiff);
            result.setMonthlyTotalScoreDiff(monthlyTotalScoreDiff);
            result.setAnnualTotalScoreImprovement(annualTotalScoreImprovement);
            result.setAnnualRwbImprovementRate(annualRwbImprovementRate);
            result.setAnnualRwbDiff(annualRwbDiff);

            return result;
        } catch (Exception e) {
            log.error("计算离峰换电策略效益失败", e);
            throw e;
        }
    }

    /**
     * 获取RWB计算规则配置
     */
    private DriverRwbCalcRuleConfig getRuleConfig(Integer ruleId) {
        if (ruleId != null) {
            // 根据规则ID获取配置
            return driverRwbCalcRuleConfigService.getById(ruleId);
        } else {
            // 获取当前生效的默认规则
            return driverRwbCalcRuleConfigService.getActiveRule();
        }
    }

    /**
     * 获取换电站使用权重
     * 注意：目前从常量获取，后续可从数据库配置
     */
    private BigDecimal getPowerStationWeight() {
        // 后续可从数据库配置中获取
        return PeakShavingCalculator.DEFAULT_POWER_STATION_WEIGHT;
    }

    /**
     * 获取最小RWB提升比例
     * 注意：目前从常量获取，后续可从数据库配置
     */
    private BigDecimal getMinRwbImprovementRate() {
        // 后续可从数据库配置中获取
        return PeakShavingCalculator.DEFAULT_MIN_RWB_IMPROVEMENT_RATE;
    }

    /**
     * 获取最大RWB提升比例
     * 注意：目前从常量获取，后续可从数据库配置
     */
    private BigDecimal getMaxRwbImprovementRate() {
        // 后续可从数据库配置中获取
        return PeakShavingCalculator.DEFAULT_MAX_RWB_IMPROVEMENT_RATE;
    }

    /**
     * 获取每年月数
     * 注意：目前从常量获取，后续可从数据库配置
     */
    private int getMonthsPerYear() {
        // 后续可从数据库配置中获取
        return PeakShavingCalculator.DEFAULT_MONTHS_PER_YEAR;
    }

}
