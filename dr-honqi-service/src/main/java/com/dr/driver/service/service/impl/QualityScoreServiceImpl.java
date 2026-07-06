package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.dr.driver.service.calculator.QualityScoreCalculator;
import com.dr.driver.service.calculator.QualityScoreCalculator.DimensionConfig;
import com.dr.driver.service.dto.QualityScoreData;
import com.dr.driver.service.dto.QualityScoreResult;
import com.dr.driver.service.entity.DriverAttendanceScoreRule;
import com.dr.driver.service.entity.DriverQualityCoefficientConfig;
import com.dr.driver.service.entity.DriverQualityScoreConfig;
import com.dr.driver.service.service.DriverAttendanceScoreRuleService;
import com.dr.driver.service.service.DriverQualityScoreBonusConfigService;
import com.dr.driver.service.service.DriverQualityScoreConfigService;
import com.dr.driver.service.service.DriverQualityCoefficientConfigService;
import com.dr.driver.service.service.QualityScoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 质素评分服务实现
 * 封装质素评分核心公式
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QualityScoreServiceImpl implements QualityScoreService {

    private final DriverQualityScoreConfigService driverQualityScoreConfigService;
    private final DriverAttendanceScoreRuleService driverAttendanceScoreRuleService;
    private final DriverQualityScoreBonusConfigService bonusConfigService;
    private final DriverQualityCoefficientConfigService qualityCoefficientConfigService;

    @Override
    public QualityScoreResult calculateQualityScore(QualityScoreData scoreData,Long driverId) {
        try {
            // 1. 加载配置（建议后续优化为缓存读取）
            Map<String, DimensionConfig> configs = loadActiveConfigs();
            List<DriverAttendanceScoreRule> attendanceRules = driverAttendanceScoreRuleService.getActiveRules();

            // 2. 计算各维度得分（提取为独立方法，保持主流程清晰）
            int safeDrivingScore = calculateSafeDrivingScore(scoreData, configs);
            int carEnvironmentScore = calculateCarEnvironmentScore(scoreData, configs);
            int powerStationScore = calculatePowerStationScore(scoreData, configs);
            int attendanceActivityScore = calculateAttendanceActivityScore(scoreData, configs, attendanceRules);

            // 3. 计算总分和系数
            BigDecimal totalQualityScore = QualityScoreCalculator.calculateTotalQualityScore(
                    safeDrivingScore, configs.get("安全驾驶").getWeight(),
                    carEnvironmentScore, configs.get("车厢环境").getWeight(),
                    powerStationScore, configs.get("换电站使用").getWeight(),
                    attendanceActivityScore, configs.get("出勤活跃度").getWeight());

            // 从配置表获取质素系数
            DriverQualityCoefficientConfig coefficientConfig = qualityCoefficientConfigService.getByScore(totalQualityScore);
            BigDecimal qualityCoefficient = QualityScoreCalculator.calculateQualityCoefficient(totalQualityScore, coefficientConfig);

            // 4. 日志记录（使用占位符，避免不必要的字符串拼接）
            if (log.isDebugEnabled()) {
                log.debug("素质评分计算完成 - 安全驾驶: {}, 车厢环境: {}, 换电站: {}, 出勤活跃度: {}, 总分: {}",
                        safeDrivingScore, carEnvironmentScore, powerStationScore, attendanceActivityScore, totalQualityScore);
            }

            return new QualityScoreResult(
                    safeDrivingScore, carEnvironmentScore, powerStationScore, attendanceActivityScore,
                    totalQualityScore, qualityCoefficient);
        } catch (Exception e) {
            log.error("计算质素评分失败, 司机ID: {}", driverId, e);
            throw e;
        }
    }

    // --- 以下是拆分出来的私有方法 ---

    private int calculateSafeDrivingScore(QualityScoreData scoreData, Map<String, DimensionConfig> configs) {
        // 优先使用传入的基础分（来自上月评分），否则使用配置
        int baseScore;
        if (scoreData.getBaseSafeDrivingScore() != null && scoreData.getBaseSafeDrivingScore() > 0) {
            baseScore = scoreData.getBaseSafeDrivingScore();
        } else {
            DimensionConfig config = configs.get("安全驾驶");
            baseScore = config != null ? config.getBaseScore() : 80;
        }

        int deduction = scoreData.getViolationDeduction();

        // 计算加分
        int bonus = 0;
        if (scoreData.getDailyMileage() > 0L) {
            // 默认逻辑：每100km加1分
            int defaultBonus = (int) (scoreData.getDailyMileage() / 100L);
            // 配置逻辑：获取配置限制
            int configuredLimit = bonusConfigService.calculateBonusScore("安全驾驶", (int) scoreData.getDailyMileage());

            // 策略：取默认计算值，但不能超过配置的限制（如果配置>0）
            bonus = (configuredLimit > 0) ? Math.min(defaultBonus, configuredLimit) : defaultBonus;
        }

        return clampScore(baseScore + bonus - deduction);
    }

    private int calculateCarEnvironmentScore(QualityScoreData scoreData, Map<String, DimensionConfig> configs) {
        // 优先使用传入的基础分（来自上月评分），否则使用配置
        int baseScore;
        if (scoreData.getBaseCarEnvironmentScore() != null && scoreData.getBaseCarEnvironmentScore() > 0) {
            baseScore = scoreData.getBaseCarEnvironmentScore();
        } else {
            DimensionConfig config = configs.get("车厢环境");
            baseScore = config != null ? config.getBaseScore() : 80;
        }
        return QualityScoreCalculator.calculateCarEnvironmentScore(
                scoreData.getComplianceBonus(), scoreData.getCarEnvironmentViolationDeduction(), baseScore);
    }

    private int calculatePowerStationScore(QualityScoreData scoreData, Map<String, DimensionConfig> configs) {
        // 优先使用传入的基础分（来自上月评分），否则使用配置
        int baseScore;
        if (scoreData.getBasePowerStationScore() != null && scoreData.getBasePowerStationScore() > 0) {
            baseScore = scoreData.getBasePowerStationScore();
        } else {
            DimensionConfig config = configs.get("换电站使用");
            baseScore = config != null ? config.getBaseScore() : 80;
        }
        return QualityScoreCalculator.calculatePowerStationScore(scoreData.getPowerStationBonus(), baseScore);
    }

    private int calculateAttendanceActivityScore(QualityScoreData scoreData, Map<String, DimensionConfig> configs, List<DriverAttendanceScoreRule> rules) {
        // 优先使用传入的基础分（来自上月评分），否则使用配置
        int baseScore;
        if (scoreData.getBaseAttendanceScore() != null && scoreData.getBaseAttendanceScore() > 0) {
            baseScore = scoreData.getBaseAttendanceScore();
        } else {
            DimensionConfig config = configs.get("出勤活跃度");
            baseScore = config != null ? config.getBaseScore() : 70;
        }

        // 如果有上月评分的基础分，直接使用（不再按班数重新计算）
        if (scoreData.getBaseAttendanceScore() != null && scoreData.getBaseAttendanceScore() > 0) {
            // 1. 计算加分（带限制）
            int bonus = bonusConfigService.calculateBonusScore("出勤活跃度", scoreData.getContinuousAttendanceDays());
            return clampScore(baseScore + bonus);
        }

        // 没有上月基础分时，按原逻辑计算
        // 1. 计算基础分
        int calculatedBaseScore;
        if (scoreData.getMonthlyShifts() == -1) {
            // 新用户默认分
            calculatedBaseScore = baseScore;
        } else {
            // 按班数计算
            calculatedBaseScore = QualityScoreCalculator.calculateActivityScoreByShifts(scoreData.getMonthlyShifts(), rules);
        }

        // 2. 计算加分（带限制）
        int bonus = bonusConfigService.calculateBonusScore("出勤活跃度", scoreData.getContinuousAttendanceDays());

        return clampScore(calculatedBaseScore + bonus);
    }

    // 辅助方法：分数截断
    private int clampScore(int score) {
        return Math.max(Math.min(score, QualityScoreCalculator.MAX_SCORE), QualityScoreCalculator.MIN_SCORE);
    }

    @Override
    public QualityScoreResult calculateAdjustedQualityScore(QualityScoreData originalScoreData, int accidentDeduction) {
        try {
            // 从数据库获取当前生效的配置
            Map<String, DimensionConfig> configs = loadActiveConfigs();

            // 从数据库获取当前生效的出勤活跃度评分规则
            List<DriverAttendanceScoreRule> attendanceRules = driverAttendanceScoreRuleService.getActiveRules();

            // 使用加分配置服务计算安全驾驶加分（带限制）
            int rawSafeBonus = (int) (originalScoreData.getContinuousSafeMileage() / 100);
            int limitedSafeBonus = bonusConfigService.calculateBonusScore("安全驾驶", rawSafeBonus);

            // 计算原始各维度得分，使用数据库配置的基准分
            // 安全驾驶：基准分 + 限制后的加分 - 扣分
            int originalSafeDrivingScore = configs.get("安全驾驶").getBaseScore() + limitedSafeBonus - originalScoreData.getViolationDeduction();
            originalSafeDrivingScore = Math.max(Math.min(originalSafeDrivingScore, QualityScoreCalculator.MAX_SCORE), QualityScoreCalculator.MIN_SCORE);

            int carEnvironmentScore = QualityScoreCalculator.calculateCarEnvironmentScore(
                    originalScoreData.getComplianceBonus(), originalScoreData.getCarEnvironmentViolationDeduction(),
                    configs.get("车厢环境").getBaseScore());

            int powerStationScore = QualityScoreCalculator.calculatePowerStationScore(
                    originalScoreData.getPowerStationBonus(),
                    configs.get("换电站使用").getBaseScore());

            // 使用加分配置服务计算出勤加分（带限制）
            int limitedAttendanceBonus = bonusConfigService.calculateBonusScore("出勤活跃度", originalScoreData.getContinuousAttendanceDays());
            int baseAttendanceScore = QualityScoreCalculator.calculateActivityScoreByShifts(originalScoreData.getMonthlyShifts(), attendanceRules);
            int attendanceActivityScore = baseAttendanceScore + limitedAttendanceBonus;
            attendanceActivityScore = Math.max(Math.min(attendanceActivityScore, QualityScoreCalculator.MAX_SCORE), QualityScoreCalculator.MIN_SCORE);

            // 计算事故后调整的安全驾驶得分
            int adjustedSafeDrivingScore = QualityScoreCalculator.adjustSafeDrivingScoreAfterAccident(
                    originalSafeDrivingScore, accidentDeduction);

            // 计算调整后的总质素评分，使用数据库配置的权重
            BigDecimal adjustedTotalScore = QualityScoreCalculator.calculateTotalQualityScore(
                    adjustedSafeDrivingScore, configs.get("安全驾驶").getWeight(),
                    carEnvironmentScore, configs.get("车厢环境").getWeight(),
                    powerStationScore, configs.get("换电站使用").getWeight(),
                    attendanceActivityScore, configs.get("出勤活跃度").getWeight());

            // 计算调整后的质素系数
            DriverQualityCoefficientConfig adjustedCoefficientConfig = qualityCoefficientConfigService.getByScore(adjustedTotalScore);
            BigDecimal adjustedQualityCoefficient = QualityScoreCalculator.calculateQualityCoefficient(adjustedTotalScore, adjustedCoefficientConfig);

            // 创建并返回调整后的结果
            return new QualityScoreResult(
                    adjustedSafeDrivingScore, carEnvironmentScore, powerStationScore, attendanceActivityScore,
                    adjustedTotalScore, adjustedQualityCoefficient, accidentDeduction);
        } catch (Exception e) {
            log.error("计算事故后调整的质素评分失败", e);
            throw e;
        }
    }

    /**
     * 从数据库加载当前生效的配置
     */
    private Map<String, DimensionConfig> loadActiveConfigs() {
        QueryWrapper<DriverQualityScoreConfig> wrapper = new QueryWrapper<>();
        wrapper.eq("is_active", 1);
        wrapper.and(w -> w.isNull("effective_start_time")
                .or().le("effective_start_time", LocalDateTime.now()));
        wrapper.and(w -> w.isNull("effective_end_time")
                .or().ge("effective_end_time", LocalDateTime.now()));
        
        java.util.List<DriverQualityScoreConfig> configs = driverQualityScoreConfigService.list(wrapper);
        
        if (configs == null || configs.isEmpty()) {
            log.warn("未找到生效的质素评分配置，使用默认配置");
            return getDefaultConfigs();
        }
        
        return QualityScoreCalculator.extractDimensionConfigs(configs);
    }

    /**
     * 获取默认配置（当数据库没有配置时使用）
     */
    private Map<String, DimensionConfig> getDefaultConfigs() {
        Map<String, DimensionConfig> defaultConfigs = new java.util.HashMap<>();
        
        DimensionConfig safeDrivingConfig = new DimensionConfig();
        safeDrivingConfig.setBaseScore(80);
        safeDrivingConfig.setWeight(new BigDecimal("0.4"));
        defaultConfigs.put("安全驾驶", safeDrivingConfig);
        
        DimensionConfig carEnvironmentConfig = new DimensionConfig();
        carEnvironmentConfig.setBaseScore(80);
        carEnvironmentConfig.setWeight(new BigDecimal("0.25"));
        defaultConfigs.put("车厢环境", carEnvironmentConfig);
        
        DimensionConfig powerStationConfig = new DimensionConfig();
        powerStationConfig.setBaseScore(80);
        powerStationConfig.setWeight(new BigDecimal("0.25"));
        defaultConfigs.put("换电站使用", powerStationConfig);
        
        DimensionConfig attendanceActivityConfig = new DimensionConfig();
        attendanceActivityConfig.setBaseScore(80);
        attendanceActivityConfig.setWeight(new BigDecimal("0.1"));
        defaultConfigs.put("出勤活跃度", attendanceActivityConfig);
        
        return defaultConfigs;
    }

}
