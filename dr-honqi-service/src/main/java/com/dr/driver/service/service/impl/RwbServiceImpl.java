package com.dr.driver.service.service.impl;

import com.dr.driver.service.calculator.RwbCalculator;
import com.dr.driver.service.dto.RwbCalculationData;
import com.dr.driver.service.dto.RwbCalculationResult;
import com.dr.driver.service.entity.DriverRwbCalcRuleConfig;
import com.dr.driver.service.service.DriverRwbCalcRuleConfigService;
import com.dr.driver.service.service.RwbService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * RWB计算服务实现
 * 封装RWB产出计算核心公式
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RwbServiceImpl implements RwbService {

    private final DriverRwbCalcRuleConfigService driverRwbCalcRuleConfigService;

    @Override
    public RwbCalculationResult calculateRwb(RwbCalculationData calculationData) {
        try {
            // 从数据库获取RWB计算规则配置
            DriverRwbCalcRuleConfig ruleConfig = getRuleConfig(calculationData.getRuleId());

            // 提取配置参数
            BigDecimal mileageRwbRate = getMileageRwbRate(ruleConfig);
            BigDecimal posCommissionRate = getPosCommissionRate(ruleConfig);
            int batterySwapReward = getBatterySwapReward(ruleConfig);

            // 计算各部分RWB产出
            int mileageMiningRwb = RwbCalculator.calculateMileageMiningRwb(
                    calculationData.getTotalMileage(),
                    mileageRwbRate,
                    calculationData.getLevelMultiplier(),
                    calculationData.getQualityCoefficient());

            int posMiningRwb = RwbCalculator.calculatePosMiningRwb(
                    calculationData.getTotalPosAmount(),
                    posCommissionRate,
                    calculationData.getLevelMultiplier(),
                    calculationData.getQualityCoefficient());

            int batterySwapRewardRwb = RwbCalculator.calculateBatterySwapRewardRwb(
                    calculationData.getBatterySwapCount(),
                    batterySwapReward);

            // 计算总产出
            int totalOutputRwb = RwbCalculator.calculateTotalOutputRwb(
                    mileageMiningRwb, posMiningRwb, batterySwapRewardRwb);

            // 计算成就奖励
            int achievementRewardRwb = RwbCalculator.calculateAchievementRewardRwb(
                    calculationData.getAchievementRewards());

            // 计算总收益
            int totalIncomeRwb = RwbCalculator.calculateTotalIncomeRwb(
                    totalOutputRwb, achievementRewardRwb);

            // 创建并返回结果
            RwbCalculationResult result = new RwbCalculationResult();
            result.setMileageMiningRwb(mileageMiningRwb);
            result.setPosMiningRwb(posMiningRwb);
            result.setBatterySwapRewardRwb(batterySwapRewardRwb);
            result.setTotalOutputRwb(totalOutputRwb);
            result.setAchievementRewardRwb(achievementRewardRwb);
            result.setTotalIncomeRwb(totalIncomeRwb);

            return result;
        } catch (Exception e) {
            log.error("计算RWB产出失败", e);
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
            // 这里需要根据实际的DriverRwbCalcRuleConfigService接口来实现
            // 假设存在获取当前生效规则的方法
            return driverRwbCalcRuleConfigService.getActiveRule();
        }
    }

    /**
     * 获取单位里程RWB
     */
    private BigDecimal getMileageRwbRate(DriverRwbCalcRuleConfig config) {
        if (config != null && config.getMileageRwbRate() != null) {
            return config.getMileageRwbRate();
        }
        return RwbCalculator.DEFAULT_MILEAGE_RWB_RATE;
    }

    /**
     * 获取交易返佣比例
     */
    private BigDecimal getPosCommissionRate(DriverRwbCalcRuleConfig config) {
        if (config != null && config.getPosCommissionRate() != null) {
            return config.getPosCommissionRate();
        }
        return RwbCalculator.DEFAULT_POS_COMMISSION_RATE;
    }

    /**
     * 获取单次换电奖励RWB
     */
    private int getBatterySwapReward(DriverRwbCalcRuleConfig config) {
        if (config != null && config.getBatterySwapReward() != null) {
            return config.getBatterySwapReward();
        }
        return RwbCalculator.DEFAULT_BATTERY_SWAP_REWARD;
    }

}
