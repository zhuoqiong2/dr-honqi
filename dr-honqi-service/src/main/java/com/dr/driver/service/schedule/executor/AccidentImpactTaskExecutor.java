package com.dr.driver.service.schedule.executor;

import com.dr.driver.service.calculator.AccidentImpactCalculator;
import com.dr.driver.service.dto.AccidentImpactCalculationData;
import com.dr.driver.service.dto.AccidentImpactCalculationResult;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.AccidentImpactService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 降级影响计算定时任务执行器
 * 用于定时计算事故对司机总评分和RWB产出的影响
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccidentImpactTaskExecutor implements TaskExecutor {

    private final AccidentImpactService accidentImpactService;
    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        StringBuilder errorMessage = new StringBuilder();

        try {
            log.info("开始执行降级影响计算任务");

            // 这里需要实现降级影响计算的逻辑
            // 1. 查询所有发生事故的司机记录
            // 示例：从数据库查询发生事故的司机记录
            // List<DriverAccident> driverAccidents = accidentService.getDriverAccidents();

            // 2. 将相对于的数据
            AccidentImpactCalculationData calculationData = new AccidentImpactCalculationData();

            // 3.返回相对于的数据
            AccidentImpactCalculationResult result = accidentImpactService.calculateAccidentImpact(calculationData);
            // 6. 将计算结果保存到数据库
            // 示例：将计算结果保存到数据库
            // accidentService.saveAccidentImpact(driverId, accidentImpactOnScore, adjustedTotalScore, rwbOutputDiff, rwbOutputDeclineRatio);

            successCount.incrementAndGet();
            log.info("降级影响计算任务执行完成，成功处理 {} 个司机", successCount.get());

            // 构建任务结果
            int finalSuccessCount = successCount.get();
            int finalFailCount = failCount.get();
            String finalErrorMessage = errorMessage.length() > 0 ? errorMessage.toString() : null;

            if (finalFailCount > 0) {
                return TaskResult.failure("部分司机降级影响计算失败，成功: " + finalSuccessCount + ", 失败: " + finalFailCount + ", 错误: " + finalErrorMessage,
                        null, null, System.currentTimeMillis() - startTime, null);
            } else {
                return TaskResult.success("所有司机降级影响计算成功，数量: " + finalSuccessCount,
                        null, null, System.currentTimeMillis() - startTime);
            }
        } catch (Exception e) {
            log.error("执行降级影响计算任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(),
                    null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    @Override
    public String getTaskType() {
        return "ACCIDENT_IMPACT";
    }
}
