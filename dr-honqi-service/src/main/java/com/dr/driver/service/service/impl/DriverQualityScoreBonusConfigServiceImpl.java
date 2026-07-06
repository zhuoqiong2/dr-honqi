package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.entity.DriverQualityScoreBonusConfig;
import com.dr.driver.service.mapper.DriverQualityScoreBonusConfigMapper;
import com.dr.driver.service.service.DriverQualityScoreBonusConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class DriverQualityScoreBonusConfigServiceImpl extends ServiceImpl<DriverQualityScoreBonusConfigMapper, DriverQualityScoreBonusConfig> implements DriverQualityScoreBonusConfigService {


    @Override
    public List<DriverQualityScoreBonusConfig> getByDimensionName(String dimensionName) {
        return baseMapper.selectByDimensionName(dimensionName);
    }

    @Override
    public List<DriverQualityScoreBonusConfig> getActiveConfigs() {
        return baseMapper.selectActiveConfigs();
    }

    @Override
    public int calculateBonusScore(String dimensionName, Object conditionValue) {
        List<DriverQualityScoreBonusConfig> bonusConfigs = getByDimensionName(dimensionName);

        if (bonusConfigs == null || bonusConfigs.isEmpty()) {
            return 0;
        }

        int totalBonus = 0;

        for (DriverQualityScoreBonusConfig config : bonusConfigs) {
            // 检查是否启用
            if (config.getIsActive() == null || config.getIsActive() != 1) {
                continue;
            }

            // 检查是否在有效期内
            if (!isEffective(config)) {
                continue;
            }

            // 检查条件是否满足
            if (!evaluateCondition(config.getConditionExpression(), conditionValue)) {
                continue;
            }

            // 计算加分
            int bonus = calculateWithLimit(config, conditionValue);
            totalBonus += bonus;
        }

        return totalBonus;
    }

    /**
     * 检查配置是否在有效期内
     */
    private boolean isEffective(DriverQualityScoreBonusConfig config) {
        java.time.LocalDateTime now = java.time.LocalDateTime.now();

        if (config.getEffectiveStartTime() != null && now.isBefore(config.getEffectiveStartTime())) {
            return false;
        }

        if (config.getEffectiveEndTime() != null && now.isAfter(config.getEffectiveEndTime())) {
            return false;
        }

        return true;
    }

    /**
     * 评估条件是否满足
     */
    private boolean evaluateCondition(String conditionExpression, Object conditionValue) {
        if (conditionExpression == null || conditionExpression.isEmpty()) {
            return true;
        }

        if (conditionValue == null) {
            return false;
        }

        try {
            // 简单的条件解析，支持常见表达式
            // 如：continuous_days >= 3, monthly_shifts >= 24, battery_swap_count >= 30, zero_charging = true

            String expr = conditionExpression.trim();

            // 处理布尔类型条件：zero_charging = true, zero_charging = false
            Pattern boolPattern = Pattern.compile("(\\w+)\\s*==\\s*(true|false)", Pattern.CASE_INSENSITIVE);
            Matcher boolMatcher = boolPattern.matcher(expr);
            if (boolMatcher.matches()) {
                String varName = boolMatcher.group(1);
                boolean expectedValue = Boolean.parseBoolean(boolMatcher.group(2));

                // 从 conditionValue 中提取布尔值
                if (conditionValue instanceof Boolean) {
                    boolean actualValue = (Boolean) conditionValue;
                    return actualValue == expectedValue;
                } else if (conditionValue instanceof String) {
                    boolean actualValue = Boolean.parseBoolean(conditionValue.toString());
                    return actualValue == expectedValue;
                }
                return false;
            }

            // 处理数值类型条件
            Pattern pattern = Pattern.compile("(\\w+)\\s*(>=|<=|>|<|==)\\s*(\\d+)");
            Matcher matcher = pattern.matcher(expr);

            if (matcher.matches()) {
                String varName = matcher.group(1);
                String operator = matcher.group(2);
                int threshold = Integer.parseInt(matcher.group(3));

                // 从 conditionValue 中提取对应的值
                // 这里假设 conditionValue 是一个包含多个字段的对象，这里简化处理
                // 实际使用时需要根据不同的维度传入对应的值
                int actualValue = 0;

                if (conditionValue instanceof Number) {
                    actualValue = ((Number) conditionValue).intValue();
                } else if (conditionValue instanceof String) {
                    actualValue = Integer.parseInt(conditionValue.toString());
                }

                return evaluate(actualValue, operator, threshold);
            }

            return true;
        } catch (Exception e) {
            log.warn("条件解析失败: {}, error: {}", conditionExpression, e.getMessage());
            return false;
        }
    }

    private boolean evaluate(int actualValue, String operator, int threshold) {
        switch (operator) {
            case ">=":
                return actualValue >= threshold;
            case "<=":
                return actualValue <= threshold;
            case ">":
                return actualValue > threshold;
            case "<":
                return actualValue < threshold;
            case "==":
                return actualValue == threshold;
            default:
                return false;
        }
    }

    /**
     * 计算加分（应用限制）
     */
    private int calculateWithLimit(DriverQualityScoreBonusConfig config, Object conditionValue) {
        BigDecimal bonusScore = config.getBonusScore();
        Integer maxBonusCount = config.getMaxBonusCount();
        BigDecimal maxBonusScore = config.getMaxBonusScore();

        if (bonusScore == null || bonusScore.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }

        // 获取实际触发次数
        int actualCount = getActualCount(config.getDimensionName(), config.getBonusItemName(), conditionValue);

        // 应用次数限制
        int limitedCount = actualCount;
        if (maxBonusCount != null && maxBonusCount > 0 && actualCount > maxBonusCount) {
            limitedCount = maxBonusCount;
        }

        // 计算基础加分
        int bonus = bonusScore.multiply(BigDecimal.valueOf(limitedCount)).intValue();

        // 应用分数上限
        if (maxBonusScore != null && maxBonusScore.compareTo(BigDecimal.ZERO) > 0) {
            if (bonus > maxBonusScore.intValue()) {
                bonus = maxBonusScore.intValue();
            }
        }

        return bonus;
    }

    /**
     * 获取实际触发次数（需要根据不同维度从数据库或计算中获取）
     * 这是一个简化实现，实际可能需要更复杂的逻辑
     */
    private int getActualCount(String dimensionName, String bonusItemName, Object conditionValue) {
        // 简化处理：直接从 conditionValue 解析
        // 实际使用时需要根据不同维度查询相关数据

        if (conditionValue instanceof Number) {
            return ((Number) conditionValue).intValue();
        }

        return 1; // 默认返回1
    }
}
