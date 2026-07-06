package com.dr.driver.service.schedule.executor;

import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.DriverRwbSummaryService;
import com.dr.driver.service.service.DriverUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * RWB产出计算定时任务执行器
 * 用于定时计算司机的RWB产出
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RwbOutputTaskExecutor implements TaskExecutor {

    private final DriverRwbSummaryService rwbSummaryService;
    private final DriverUserService driverUserService;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        StringBuilder errorMessage = new StringBuilder();

        try {
            log.info("开始执行RWB产出计算任务");

            // 获取上一个月，格式YYYYMM（每月1号计算上个月的RWB）
            String currentMonth = LocalDate.now().minusMonths(1).format(DateTimeFormatter.ofPattern("yyyyMM"));
            log.info("计算月份: {}", currentMonth);

            // 查询所有状态正常的司机
            List<DriverUser> drivers = driverUserService.list();
            List<Long> driverIds = drivers.stream()
                    .filter(d -> d.getAccountStatus() != null && d.getAccountStatus() == 1)
                    .map(DriverUser::getId)
                    .collect(Collectors.toList());

            log.info("开始处理 {} 个司机的RWB产出", driverIds.size());

            for (Long driverId : driverIds) {
                try {
                    // 调用Service计算并更新汇总表(按日)
                    LocalDate yesterday = LocalDate.now().minusDays(1);
                    String yesterdayStr = yesterday.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    boolean success = rwbSummaryService.calculateAndUpdateDailySummary(driverId, yesterdayStr);
                    if (success) {
                        successCount.incrementAndGet();
                    } else {
                        failCount.incrementAndGet();
                        errorMessage.append("司机ID: " + driverId + " 更新综合表失败; ");
                    }
                } catch (Exception e) {
                    failCount.incrementAndGet();
                    errorMessage.append("司机ID: " + driverId + " 处理失败: " + e.getMessage() + "; ");
                    log.error("处理司机 {} 的RWB产出计算失败: {}", driverId, e.getMessage(), e);
                }
            }
            log.info("RWB产出计算任务执行完成，成功处理 {} 个司机", successCount.get());

            // 构建任务结果
            int finalSuccessCount = successCount.get();
            int finalFailCount = failCount.get();
            String finalErrorMessage = errorMessage.length() > 0 ? errorMessage.toString() : null;

            if (finalFailCount > 0) {
                return TaskResult.failure("部分司机RWB产出计算失败，成功: " + finalSuccessCount + ", 失败: " + finalFailCount + ", 错误: " + finalErrorMessage,
                        null, null, System.currentTimeMillis() - startTime, null);
            } else {
                return TaskResult.success("所有司机RWB产出计算成功，数量: " + finalSuccessCount,
                        null, null, System.currentTimeMillis() - startTime);
            }
        } catch (Exception e) {
            log.error("执行RWB产出计算任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(),
                    null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    @Override
    public String getTaskType() {
        return "RWB_OUTPUT";
    }
}
