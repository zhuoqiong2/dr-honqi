package com.dr.driver.service.calculator;

import com.dr.driver.service.entity.DriverAttendanceScoreRule;
import com.dr.driver.service.entity.DriverQualityCoefficientConfig;
import com.dr.driver.service.entity.DriverQualityScoreConfig;
import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 质素评分计算器
 * 封装质素评分核心公式
 * 参考文档：Trident Platform 司機忠誠計劃 - 龍騎士等級系統
 * 评分维度权重：
 * - 安全驾驶：40%（基础分80分）
 * - 车厢环境：25%（基础分80分）
 * - 换电站使用：25%（基础分80分）
 * - 出勤活跃度：10%（基础分70分）
 */
public class QualityScoreCalculator {

    // 文档默认权重
    public static final BigDecimal DEFAULT_SAFE_DRIVING_WEIGHT = new BigDecimal("0.40");
    public static final BigDecimal DEFAULT_CAR_ENVIRONMENT_WEIGHT = new BigDecimal("0.25");
    public static final BigDecimal DEFAULT_POWER_STATION_WEIGHT = new BigDecimal("0.25");
    public static final BigDecimal DEFAULT_ATTENDANCE_WEIGHT = new BigDecimal("0.10");

    // 基础分数
    public static final int DEFAULT_BASE_SCORE = 80;
    public static final int DEFAULT_ATTENDANCE_BASE_SCORE = 70;

    // 分数上限
    public static final int MAX_SCORE = 100;
    public static final int MIN_SCORE = 40; // 出勤活跃度保底分数

    /**
     * 计算安全驾驶维度得分
     * 安全驾驶基础得分 = 基准分 + 连续安全驾驶加分 - 违规扣分总和
     * 连续安全驾驶加分 = 连续安全驾驶里程 (km) / 100 × 1分
     * 安全驾驶最终得分 = MIN(安全驾驶基础得分, 100分)
     * 扣分规则：
     * - 急煞(>0.5g)：每次 -2分
     * - 超速(>限速10%)：每次 -3分
     * - 急弯(>0.4g横向)：每次 -1分
     * - 事故：每次 -10分
     */
    public static int calculateSafeDrivingScore(long continuousSafeMileage, int violationDeduction, int baseScore) {
        // 连续安全驾驶加分 = 连续安全驾驶里程 (km) / 100 × 1分
        int safeDrivingBonus = (int) (continuousSafeMileage / 100);

        // 安全驾驶基础得分
        int score = baseScore + safeDrivingBonus - violationDeduction;

        // 上限约束，最少40分
        return Math.max(Math.min(score, MAX_SCORE), MIN_SCORE);
    }

    /**
     * 计算车厢环境维度得分
     * 车厢环境得分 = 基准分 + 合规奖励分 - 违规扣分总和
     * 扣分规则：
     * - 吸烟警报：每次 -10分
     * - 定期检查不合格：每次 -15分
     * - 设备损坏未报修：每次 -8分
     * 加分规则：
     * - 定期检查优良：+5分
     */
    public static int calculateCarEnvironmentScore(int complianceBonus, int violationDeduction, int baseScore) {
        int score = baseScore + complianceBonus - violationDeduction;
        return Math.max(Math.min(score, MAX_SCORE), 0);
    }

    /**
     * 计算换电站使用维度得分
     * 换电站使用得分 = 基准分 + 换电奖励分总和
     *
     * 加分规则：
     * - 月换电达标(>=30次)：+5分
     * - 月换电优秀(>=50次)：+10分
     * - 纯换电模式(当月零充电)：+5分
     * - 离峰时段换电(>=50%)：+3分
     * - 问题反馈奖励：+2分
     */
    public static int calculatePowerStationScore(int powerStationBonus, int baseScore) {
        int score = baseScore + powerStationBonus;
        return Math.max(Math.min(score, MAX_SCORE), 0);
    }

    /**
     * 计算出勤活跃度维度得分
     * 分数规则：
     * - 24+更：100分（全勤）
     * - 22-23更：95分
     * - 18-21更：90分
     * - 15-17更：85分
     * - 12-14更：80分
     * - 8-11更：70分
     * - 4-7更：55分
     * - <4更：40分（保底）
     * 额外加分：
     * - 连续30天出勤：+5分
     */
    public static int calculateAttendanceActivityScore(int monthlyShifts, int continuousAttendanceDays, int fullAttendanceStandard, int baseScore, List<DriverAttendanceScoreRule> rules) {
        int score = calculateActivityScoreByShifts(monthlyShifts, rules);

        // 额外加分：连续30天出勤 +5分
        if (continuousAttendanceDays >= 30) {
            score += 5;
        }

        return Math.max(Math.min(score, MAX_SCORE), MIN_SCORE);
    }

    /**
     * 计算出勤活跃度维度得分（兼容旧版本，无连续天数参数）
     */
    public static int calculateAttendanceActivityScore(int monthlyShifts, int fullAttendanceStandard, int baseScore, List<DriverAttendanceScoreRule> rules) {
        return calculateAttendanceActivityScore(monthlyShifts, 0, fullAttendanceStandard, baseScore, rules);
    }

    /**
     * 根据月活跃班数计算活跃度得分（从数据库规则获取）
     * 如果没有配置规则，则使用默认硬编码逻辑
     */
    public static int calculateActivityScoreByShifts(int monthlyShifts, List<DriverAttendanceScoreRule> rules) {
        // 如果没有规则或规则为空，使用默认逻辑
        if (rules == null || rules.isEmpty()) {
            return calculateActivityScoreByShiftsDefault(monthlyShifts);
        }

        // 按优先级排序（priority越小越优先）
        List<DriverAttendanceScoreRule> sortedRules = rules.stream()
                .filter(r -> r.getIsActive() != null && r.getIsActive() == 1)
                .sorted((r1, r2) -> {
                    Integer p1 = r1.getPriority();
                    Integer p2 = r2.getPriority();
                    if (p1 == null) p1 = 999;
                    if (p2 == null) p2 = 999;
                    return p1.compareTo(p2);
                })
                .collect(java.util.stream.Collectors.toList());

        // 遍历规则，找到第一个匹配的规则
        for (DriverAttendanceScoreRule rule : sortedRules) {
            Integer minShifts = rule.getMinShifts();
            Integer maxShifts = rule.getMaxShifts();
            Integer score = rule.getScore();

            if (score == null) {
                continue;
            }

            boolean matches = true;
            if (minShifts != null && monthlyShifts < minShifts) {
                matches = false;
            }
            if (maxShifts != null && monthlyShifts >= maxShifts) {
                matches = false;
            }

            if (matches) {
                return score;
            }
        }

        // 没有匹配的规则，使用默认逻辑
        return calculateActivityScoreByShiftsDefault(monthlyShifts);
    }

    /**
     * 根据月活跃班数计算活跃度得分（默认硬编码逻辑）
     */
    public static int calculateActivityScoreByShifts(int monthlyShifts) {
        return calculateActivityScoreByShiftsDefault(monthlyShifts);
    }

    /**
     * 默认硬编码逻辑（保底分数40分）
     */
    private static int calculateActivityScoreByShiftsDefault(int monthlyShifts) {
        if (monthlyShifts >= 24) {
            return 100; // 全勤
        } else if (monthlyShifts >= 22) {
            return 95;  // 非常活跃
        } else if (monthlyShifts >= 18) {
            return 90;  // 活跃
        } else if (monthlyShifts >= 15) {
            return 85;  // 良好
        } else if (monthlyShifts >= 12) {
            return 80;  // 基准达标
        } else if (monthlyShifts >= 8) {
            return 70;  // 一般
        } else if (monthlyShifts >= 4) {
            return 55;  // 低活跃
        } else {
            return 40;  // 严重低活跃（保底）
        }
    }

    /**
     * 事故后评分调整
     * 调整后安全驾驶得分 = 事故前安全驾驶得分 - 事故扣分
     */
    public static int adjustSafeDrivingScoreAfterAccident(int preAccidentScore, int accidentDeduction) {
        int adjustedScore = preAccidentScore - accidentDeduction;
        return Math.max(adjustedScore, 0); // 确保分数不为负
    }

    /**
     * 计算总质素评分
     * 总质素评分 = (安全驾驶得分 × 40%)+(车厢环境得分 × 25%)+(换电站使用得分 × 25%)+(出勤活跃度得分 × 10%)
     */
    public static BigDecimal calculateTotalQualityScore(
            int safeDrivingScore, BigDecimal safeDrivingWeight,
            int carEnvironmentScore, BigDecimal carEnvironmentWeight,
            int powerStationScore, BigDecimal powerStationWeight,
            int attendanceActivityScore, BigDecimal attendanceActivityWeight) {
        BigDecimal totalScore = (
            BigDecimal.valueOf(safeDrivingScore).multiply(safeDrivingWeight != null ? safeDrivingWeight : DEFAULT_SAFE_DRIVING_WEIGHT).add(
            BigDecimal.valueOf(carEnvironmentScore).multiply(carEnvironmentWeight != null ? carEnvironmentWeight : DEFAULT_CAR_ENVIRONMENT_WEIGHT)).add(
            BigDecimal.valueOf(powerStationScore).multiply(powerStationWeight != null ? powerStationWeight : DEFAULT_POWER_STATION_WEIGHT)).add(
            BigDecimal.valueOf(attendanceActivityScore).multiply(attendanceActivityWeight != null ? attendanceActivityWeight : DEFAULT_ATTENDANCE_WEIGHT))
        );

        // 四舍五入取整
        return totalScore.setScale(0, RoundingMode.HALF_UP);
    }

    /**
     * 质素系数映射（可配置）
     * 90-100分：卓越
     * 80-89分：优良
     * 70-79分：标准
     * 60-69分：需改善
     * <60分：警告
     *
     * @param totalQualityScore 质素评分
     * @param coefficientConfig 如果传入配置则使用配置，否则使用默认硬编码
     */
    public static BigDecimal calculateQualityCoefficient(BigDecimal totalQualityScore, DriverQualityCoefficientConfig coefficientConfig) {
        if (totalQualityScore == null) {
            return new BigDecimal("1.00");
        }

        // 如果有配置表数据，优先使用配置表
        if (coefficientConfig != null && coefficientConfig.getCoefficient() != null) {
            return coefficientConfig.getCoefficient();
        }

        // 无配置数据时使用默认硬编码
        int score = totalQualityScore.intValue();
        if (score >= 90) {
            return new BigDecimal("1.20");
        } else if (score >= 80) {
            return new BigDecimal("1.10");
        } else if (score >= 70) {
            return new BigDecimal("1.00");
        } else if (score >= 60) {
            return new BigDecimal("0.85");
        } else {
            return new BigDecimal("0.70");
        }
    }


    /**
     * 计算调整后的总质素评分
     * 调整后总质素评分 = 原预估总评分 - (事故扣分 × 安全驾驶权重40%)
     */
    public static int calculateAdjustedTotalScore(int originalTotalScore, int accidentDeduction, BigDecimal safeDrivingWeight) {
        BigDecimal weight = safeDrivingWeight != null ? safeDrivingWeight : DEFAULT_SAFE_DRIVING_WEIGHT;
        BigDecimal deduction = BigDecimal.valueOf(accidentDeduction).multiply(weight);
        int adjustedScore = originalTotalScore - deduction.setScale(0, RoundingMode.HALF_UP).intValue();
        return Math.max(adjustedScore, 0); // 确保分数不为负
    }

    /**
     * 从配置列表中提取维度权重和基准分
     */
    public static Map<String, DimensionConfig> extractDimensionConfigs(java.util.List<DriverQualityScoreConfig> configs) {
        Map<String, DimensionConfig> configMap = new HashMap<>();
        if (configs != null) {
            for (DriverQualityScoreConfig config : configs) {
                DimensionConfig dimensionConfig = new DimensionConfig();
                dimensionConfig.setBaseScore(config.getBaseScore() != null ? config.getBaseScore().intValue() : DEFAULT_BASE_SCORE);
                dimensionConfig.setWeight(config.getDimensionWeight());
                configMap.put(config.getDimensionName(), dimensionConfig);
            }
        }
        return configMap;
    }

    /**
     * 维度配置类
     */
    @Getter
    public static class DimensionConfig {
        private int baseScore;
        private BigDecimal weight;

        public void setBaseScore(int baseScore) {
            this.baseScore = baseScore;
        }

        public void setWeight(BigDecimal weight) {
            this.weight = weight;
        }
    }

}
