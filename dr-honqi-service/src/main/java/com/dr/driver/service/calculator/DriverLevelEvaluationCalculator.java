package com.dr.driver.service.calculator;

import com.dr.driver.service.dto.EvaluationData;
import com.dr.driver.service.entity.DriverLevelConfig;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 司机等级评估计算器
 * 封装晋升评估核心公式
 */
public class DriverLevelEvaluationCalculator {

    /**
     * 评估里程是否达标
     */
    public static boolean evaluateMileage(Long actual, Integer required) {
        return actual != null && required != null && actual >= required;
    }

    /**
     * 评估POS交易金额是否达标
     */
    public static boolean evaluatePosAmount(BigDecimal actual, Integer required) {
        return actual != null && required != null && actual.compareTo(BigDecimal.valueOf(required)) >= 0;
    }

    /**
     * 评估素质评分是否达标
     */
    public static boolean evaluateQualityScore(Integer actual, Integer required) {
        return actual != null && required != null && actual >= required;
    }

    /**
     * 评估月活跃更数是否达标
     */
    public static boolean evaluateMonthlyShifts(Integer actual, Integer required) {
        return actual != null && required != null && actual >= required;
    }

    /**
     * 计算预计达标时间（月）
     */
    public static int calculateEstimatedMonths(EvaluationData currentData, DriverLevelConfig levelConfig) {
        int maxMonths = 0;

        // 计算里程预计达标时间
        if (currentData.getActualMileage() < levelConfig.getCumulativeMileage()) {
            long mileageGap = levelConfig.getCumulativeMileage() - currentData.getActualMileage();
            // 假设每月平均行驶2000公里
            int monthsForMileage = (int) Math.ceil((double) mileageGap / 2000);
            maxMonths = Math.max(maxMonths, monthsForMileage);
        }

        // 计算POS交易金额预计达标时间
        if (currentData.getActualPosAmount().compareTo(levelConfig.getCumulativePosAmount()) < 0) {
            BigDecimal posGap = levelConfig.getCumulativePosAmount().subtract(currentData.getActualPosAmount());
            // 假设每月平均POS交易10000港币
            int monthsForPos = (int) Math.ceil(posGap.divide(new BigDecimal(10000), 0, RoundingMode.UP).doubleValue());
            maxMonths = Math.max(maxMonths, monthsForPos);
        }

        // 计算月活跃更数预计达标时间
        if (currentData.getActualMonthlyShifts() < levelConfig.getMinMonthlyShifts()) {
            // 月活跃更数通常是月度指标，预计1个月
            maxMonths = Math.max(maxMonths, 1);
        }

        // 素质评分通常是月度指标，预计1个月
        if (currentData.getActualQualityScore() < levelConfig.getMinQualityScore()) {
            maxMonths = Math.max(maxMonths, 1);
        }

        return Math.max(maxMonths, 1); // 至少返回1个月
    }

}
