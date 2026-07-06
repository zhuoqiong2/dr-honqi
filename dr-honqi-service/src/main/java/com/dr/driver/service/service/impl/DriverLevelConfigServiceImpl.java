package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.entity.DriverLevelConfig;
import com.dr.driver.service.mapper.DriverLevelConfigMapper;
import com.dr.driver.service.service.DriverLevelConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 司机等级配置Service实现
 */
@Slf4j
@Service
public class DriverLevelConfigServiceImpl extends ServiceImpl<DriverLevelConfigMapper, DriverLevelConfig> implements DriverLevelConfigService {

    @Override
    public DriverLevelConfig getByLevel(Integer level) {
        LambdaQueryWrapper<DriverLevelConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DriverLevelConfig::getLevel, level);
        wrapper.eq(DriverLevelConfig::getIsActive, 1);
        return this.getOne(wrapper);
    }

    @Override
    public List<DriverLevelConfig> getAllActiveLevels() {
        LambdaQueryWrapper<DriverLevelConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DriverLevelConfig::getIsActive, 1);
        wrapper.orderByAsc(DriverLevelConfig::getLevel);
        return this.list(wrapper);
    }

    @Override
    public DriverLevelConfig getNextLevel(Integer currentLevel, Integer totalMileage, BigDecimal totalPosAmount,
                                            Integer avgQualityScore, Integer monthlyShifts) {
        // 获取所有启用的等级配置
        List<DriverLevelConfig> levels = getAllActiveLevels();

        // 过滤出比当前等级高的等级，并按等级升序排列
        List<DriverLevelConfig> higherLevels = levels.stream()
                .filter(l -> l.getLevel() > currentLevel)
                .sorted(Comparator.comparingInt(DriverLevelConfig::getLevel))
                .collect(Collectors.toList());

        // 检查是否满足晋升条件
        for (DriverLevelConfig level : higherLevels) {
            // 累计里程要求
            boolean mileageMet = totalMileage >= level.getCumulativeMileage();
            // 累计POS要求
            boolean posMet = totalPosAmount.compareTo(level.getCumulativePosAmount()) >= 0;
            // 最低质素评分要求（0表示不限制）
            boolean qualityMet = level.getMinQualityScore() == null || level.getMinQualityScore() == 0
                    || (avgQualityScore != null && avgQualityScore >= level.getMinQualityScore());
            // 月活跃班数要求（0表示不限制）
            boolean shiftsMet = level.getMinMonthlyShifts() == null || level.getMinMonthlyShifts() == 0
                    || (monthlyShifts != null && monthlyShifts >= level.getMinMonthlyShifts());

            if (mileageMet && posMet && qualityMet && shiftsMet) {
                return level;
            }
        }

        return null;
    }

    /**
     * 兼容旧方法，默认不检查质素评分和班数
     */
    public DriverLevelConfig getNextLevel(Integer currentLevel, Integer totalMileage, BigDecimal totalPosAmount) {
        return getNextLevel(currentLevel, totalMileage, totalPosAmount, null, null);
    }
}
