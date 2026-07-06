package com.dr.driver.service.schedule.executor;

import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.DriverMonthlyStatsService;
import com.dr.driver.service.service.DriverUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 月度数据换算定时任务执行器
 * 每月1号凌晨将上个月的数据标记为已换算
 * 标记后，driver_monthly_stats表的is_converted=1
 * 后续计算素质评分时将使用已保存的加分，不再实时计算
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MonthlyStatsConvertTaskExecutor implements TaskExecutor {

    private final DriverUserService driverUserService;
    private final DriverMonthlyStatsService monthlyStatsService;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        int successCount = 0;
        int failCount = 0;
        StringBuilder errorMessage = new StringBuilder();

        try {
            log.info("开始执行月度数据换算任务");

            // 获取所有状态正常的司机
            List<DriverUser> activeDrivers = driverUserService.getUserAccountStatusList();

            log.info("开始处理 {} 个司机的月度数据换算", activeDrivers.size());

            for (DriverUser driver : activeDrivers) {
                try {
                    Long driverId = driver.getId();
                    // 将上个月的数据标记为已换算
                    monthlyStatsService.markAsConverted(driverId);
                    successCount++;

                } catch (Exception e) {
                    failCount++;
                    errorMessage.append("司机ID: ").append(driver.getId()).append("，").append(e.getMessage()).append("；");
                    log.error("处理司机 {} 的月度数据换算失败: {}", driver.getId(), e.getMessage(), e);
                }
            }

            log.info("月度数据换算任务执行完成，成功: {} 个司机，失败: {} 个", successCount, failCount);

            if (failCount > 0) {
                return TaskResult.failure("部分司机月度数据换算失败，成功: " + successCount + "，失败: " + failCount + "，错误: " + errorMessage,
                        null, null, System.currentTimeMillis() - startTime, null);
            } else {
                return TaskResult.success("所有司机月度数据换算成功，数量: " + successCount,
                        null, null, System.currentTimeMillis() - startTime);
            }

        } catch (Exception e) {
            log.error("执行月度数据换算任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(),
                    null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    @Override
    public String getTaskType() {
        return "MONTHLY_STATS_CONVERT";
    }
}
