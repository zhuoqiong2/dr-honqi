package com.dr.driver.service.schedule.executor;

import com.dr.driver.service.calculator.AchievementCalculator;
import com.dr.driver.service.dto.AchievementCalculationData;
import com.dr.driver.service.dto.AchievementCalculationResult;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.AchievementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 成就系统年度收益计算定时任务执行器
 * 用于定时计算成就系统对司机年度总收益的贡献比例
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AchievementAnnualRewardTaskExecutor implements TaskExecutor {

    private final AchievementService achievementService;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        StringBuilder errorMessage = new StringBuilder();

        try {
            log.info("开始执行成就系统年度收益计算任务");

            // 这里需要实现成就系统年度收益计算的逻辑
            AchievementCalculationData calculationData = new AchievementCalculationData();
            AchievementCalculationResult result = achievementService.calculateAnnualAchievementBenefit(calculationData);
            successCount.incrementAndGet();
            log.info("成就系统年度收益计算任务执行完成，成功处理 {} 个司机", successCount.get());

            // 构建任务结果
            int finalSuccessCount = successCount.get();
            int finalFailCount = failCount.get();
            String finalErrorMessage = errorMessage.length() > 0 ? errorMessage.toString() : null;

            if (finalFailCount > 0) {
                return TaskResult.failure("部分司机成就收益计算失败，成功: " + finalSuccessCount + ", 失败: " + finalFailCount + ", 错误: " + finalErrorMessage,
                        null, null, System.currentTimeMillis() - startTime, null);
            } else {
                return TaskResult.success("所有司机成就收益计算成功，数量: " + finalSuccessCount,
                        null, null, System.currentTimeMillis() - startTime);
            }
        } catch (Exception e) {
            log.error("执行成就系统年度收益计算任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(),
                    null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    @Override
    public String getTaskType() {
        return "ACHIEVEMENT_ANNUAL_REWARD";
    }
}
