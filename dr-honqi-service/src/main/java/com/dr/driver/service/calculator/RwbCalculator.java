package com.dr.driver.service.calculator;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * RWB产出计算器
 * 封装RWB产出计算核心公式
 * 参考文档：Trident Platform 司機忠誠計劃 - 龍騎士等級系統
 */
public class RwbCalculator {

    // 默认常量定义（Tier 1 见习龙骑士基础值）
    public static final BigDecimal DEFAULT_MILEAGE_RWB_RATE = new BigDecimal("0.30"); // 基础单位里程RWB
    public static final BigDecimal DEFAULT_POS_COMMISSION_RATE = new BigDecimal("0.02"); // 交易返佣比例 2%
    public static final int DEFAULT_BATTERY_SWAP_REWARD = 5; // 单次换电奖励RWB
    public static final BigDecimal DEFAULT_CONTINUOUS_WORK_BONUS = new BigDecimal("0.10"); // 连续工作加成 10%

    /**
     * 计算里程挖矿RWB
     * 里程挖矿RWB = 当月总行驶里程(km) × 单位里程RWB × 等级倍率 × 质素系数
     */
    public static int calculateMileageMiningRwb(BigDecimal totalMileage, BigDecimal mileageRwbRate, BigDecimal levelMultiplier, BigDecimal qualityCoefficient) {
        if (totalMileage == null || totalMileage.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        // 使用传入的配置，如果为null则使用默认值
        BigDecimal rate = (mileageRwbRate != null && mileageRwbRate.compareTo(BigDecimal.ZERO) > 0) ? mileageRwbRate : DEFAULT_MILEAGE_RWB_RATE;
        BigDecimal multiplier = (levelMultiplier != null && levelMultiplier.compareTo(BigDecimal.ZERO) > 0) ? levelMultiplier : BigDecimal.ONE;
        BigDecimal coefficient = (qualityCoefficient != null && qualityCoefficient.compareTo(BigDecimal.ZERO) > 0) ? qualityCoefficient : BigDecimal.ONE;

        BigDecimal rwb = totalMileage.multiply(rate).multiply(multiplier).multiply(coefficient);
        return rwb.setScale(0, RoundingMode.HALF_UP).intValue();
    }

    /**
     * 计算里程挖矿RWB（带连续工作加成）
     * 连续工作4小时以上可获得10%加成
     */
    public static int calculateMileageMiningRwbWithBonus(BigDecimal totalMileage, BigDecimal mileageRwbRate,
                                                          BigDecimal levelMultiplier, BigDecimal qualityCoefficient,
                                                          boolean hasContinuousWorkBonus) {
        int baseRwb = calculateMileageMiningRwb(totalMileage, mileageRwbRate, levelMultiplier, qualityCoefficient);

        // 连续工作加成
        if (hasContinuousWorkBonus) {
            BigDecimal bonus = BigDecimal.valueOf(baseRwb).multiply(DEFAULT_CONTINUOUS_WORK_BONUS);
            return baseRwb + bonus.setScale(0, RoundingMode.HALF_UP).intValue();
        }
        return baseRwb;
    }

    /**
     * 计算POS交易挖矿RWB
     * POS交易挖矿RWB = 当月POS交易总额(HKD) × 交易返佣比例 × 等级倍率 × 质素系数
     */
    public static int calculatePosMiningRwb(BigDecimal totalPosAmount, BigDecimal posCommissionRate, BigDecimal levelMultiplier) {
        return calculatePosMiningRwb(totalPosAmount, posCommissionRate, levelMultiplier, null);
    }

    /**
     * 计算POS交易挖矿RWB（带质素系数）
     * POS交易挖矿RWB = 当月POS交易总额(HKD) × 交易返佣比例 × 等级倍率 × 质素系数
     * @param qualityCoefficient 质素系数，传入null则不使用
     */
    public static int calculatePosMiningRwb(BigDecimal totalPosAmount, BigDecimal posCommissionRate, BigDecimal levelMultiplier, BigDecimal qualityCoefficient) {
        if (totalPosAmount == null || totalPosAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        // 使用传入的配置，如果为null则使用默认值
        BigDecimal rate = (posCommissionRate != null && posCommissionRate.compareTo(BigDecimal.ZERO) > 0) ? posCommissionRate : DEFAULT_POS_COMMISSION_RATE;
        BigDecimal multiplier = (levelMultiplier != null && levelMultiplier.compareTo(BigDecimal.ZERO) > 0) ? levelMultiplier : BigDecimal.ONE;

        BigDecimal rwb = totalPosAmount.multiply(rate).multiply(multiplier);
        // 质素系数：文档规定使用
        if (qualityCoefficient != null && qualityCoefficient.compareTo(BigDecimal.ZERO) > 0) {
            rwb = rwb.multiply(qualityCoefficient);
        }
        return rwb.setScale(0, RoundingMode.HALF_UP).intValue();
    }

    /**
     * 计算换电站奖励RWB
     * 换电站奖励RWB = 当月换电次数 × 单次换电奖励RWB
     */
    public static int calculateBatterySwapRewardRwb(int batterySwapCount, Integer batterySwapReward) {
        if (batterySwapCount <= 0) {
            return 0;
        }
        int reward = (batterySwapReward != null && batterySwapReward > 0) ? batterySwapReward : DEFAULT_BATTERY_SWAP_REWARD;
        return batterySwapCount * reward;
    }

    /**
     * 计算当月总产出RWB
     * 当月总产出RWB = 里程挖矿RWB + POS交易挖矿RWB + 换电站奖励RWB
     */
    public static int calculateTotalOutputRwb(int mileageMiningRwb, int posMiningRwb, int batterySwapRewardRwb) {
        return mileageMiningRwb + posMiningRwb + batterySwapRewardRwb;
    }

    /**
     * 计算当月总收益RWB
     * 当月总收益RWB = 当月总产出RWB + 当月成就总奖励RWB
     */
    public static int calculateTotalIncomeRwb(int totalOutputRwb, int achievementRewardRwb) {
        return totalOutputRwb + achievementRewardRwb;
    }

    /**
     * 计算当月成就总奖励RWB
     * 当月成就总奖励RWB = 所有解锁成就奖励RWB之和
     */
    public static int calculateAchievementRewardRwb(int[] achievementRewards) {
        if (achievementRewards == null || achievementRewards.length == 0) {
            return 0;
        }
        int totalReward = 0;
        for (int reward : achievementRewards) {
            totalReward += reward;
        }
        return totalReward;
    }

}
