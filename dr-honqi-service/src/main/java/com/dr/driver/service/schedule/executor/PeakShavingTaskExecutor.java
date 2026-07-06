package com.dr.driver.service.schedule.executor;

import com.dr.driver.service.calculator.PeakShavingCalculator;
import com.dr.driver.service.dto.PeakShavingCalculationData;
import com.dr.driver.service.dto.PeakShavingCalculationResult;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.PeakShavingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 削峰填谷计算定时任务执行器
 * 用于定时计算司机的削峰填谷效果
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PeakShavingTaskExecutor implements TaskExecutor {

    private final PeakShavingService peakShavingService;
    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        StringBuilder errorMessage = new StringBuilder();

        try {
            log.info("开始执行削峰填谷计算任务");

            PeakShavingCalculationData calculationData = new PeakShavingCalculationData();
            PeakShavingCalculationResult result = peakShavingService.calculatePeakShavingBenefit(calculationData);
            // 将计算结果保存到数据库
            // peakShavingService.saveDriverPeakShavingData(driverId, powerStationScoreDiff, totalScoreDiff, annualTotalScoreImprovement, annualRwbImprovementRate, annualRwbDiff);

            successCount.incrementAndGet();
            log.info("削峰填谷计算任务执行完成，成功处理 {} 个司机", successCount.get());

            // 构建任务结果
            int finalSuccessCount = successCount.get();
            int finalFailCount = failCount.get();
            String finalErrorMessage = errorMessage.length() > 0 ? errorMessage.toString() : null;

            if (finalFailCount > 0) {
                return TaskResult.failure("部分司机削峰填谷计算失败，成功: " + finalSuccessCount + ", 失败: " + finalFailCount + ", 错误: " + finalErrorMessage,
                        null, null, System.currentTimeMillis() - startTime, null);
            } else {
                return TaskResult.success("所有司机削峰填谷计算成功，数量: " + finalSuccessCount,
                        null, null, System.currentTimeMillis() - startTime);
            }
        } catch (Exception e) {
            log.error("执行削峰填谷计算任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(),
                    null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    @Override
    public String getTaskType() {
        return "PEAK_SHAVING";
    }
}
