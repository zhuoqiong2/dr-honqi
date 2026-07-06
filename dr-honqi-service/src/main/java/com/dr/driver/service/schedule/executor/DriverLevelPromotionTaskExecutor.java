package com.dr.driver.service.schedule.executor;

import com.dr.driver.service.entity.DriverLevelConfig;
import com.dr.driver.service.entity.DriverQualityScoreSummary;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.mapper.DriverVehicleOrderMapper;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.DriverLevelConfigService;
import com.dr.driver.service.service.DriverQualityScoreSummaryService;
import com.dr.driver.service.service.DriverUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 司机等级晋升定时任务执行器
 * 定时检查并执行司机等级晋升
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DriverLevelPromotionTaskExecutor implements TaskExecutor {

    private final DriverUserService driverUserService;
    private final DriverLevelConfigService levelConfigService;
    private final DriverVehicleOrderMapper driverVehicleOrderMapper;
    private final DriverQualityScoreSummaryService qualityScoreSummaryService;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        AtomicInteger promotionCount = new AtomicInteger(0);
        AtomicInteger checkCount = new AtomicInteger(0);
        StringBuilder errorMessage = new StringBuilder();

        try {
            log.info("开始执行司机等级晋升任务");

            // 获取当月
            String currentMonth = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
            String yesterday = LocalDateTime.now().minusDays(1).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

            // 获取所有状态正常的司机
            List<DriverUser> drivers = driverUserService.list();
            List<DriverUser> activeDrivers = drivers.stream()
                    .filter(d -> d.getAccountStatus() != null && d.getAccountStatus() == 1)
                    .collect(java.util.stream.Collectors.toList());

            log.info("开始检查 {} 个司机的等级晋升", activeDrivers.size());

            for (DriverUser driver : activeDrivers) {
                try {
                    checkCount.incrementAndGet();

                    // 获取司机当前等级（从 driver_user 表的 level 字段）
                    Integer currentLevel = driver.getLevel();
                    if (currentLevel == null) {
                        currentLevel = 1; // 默认1级
                    }

                    // 从订单表聚合获取累计里程和POS交易
                    BigDecimal totalMileageDecimal = driverVehicleOrderMapper.sumTotalMileageByDriverId(driver.getId());
                    BigDecimal totalPosAmount = driverVehicleOrderMapper.sumTotalPosAmountByDriverId(driver.getId());
                    Integer totalMileage = totalMileageDecimal != null ? totalMileageDecimal.intValue() : 0;

                    // 获取当月最新一天的质素评分（作为当月平均评分）
                    DriverQualityScoreSummary qualitySummary = qualityScoreSummaryService.getByDriverIdAndDate(driver.getId(), yesterday);
                    Integer avgQualityScore = qualitySummary != null && qualitySummary.getTotalQualityScore() != null
                            ? qualitySummary.getTotalQualityScore().intValue() : null;
                    // 获取当月出勤班数（从质素评分表的attendance_shifts获取）
                    Integer monthlyShifts = qualitySummary != null ? qualitySummary.getAttendanceShifts() : null;

                    // 检查是否可以晋升（包含质素评分和月活跃班数条件）
                    DriverLevelConfig nextLevel = levelConfigService.getNextLevel(currentLevel, totalMileage, totalPosAmount,
                            avgQualityScore, monthlyShifts);

                    if (nextLevel != null) {
                        // 执行晋升
                        driver.setLevel(nextLevel.getLevel());
                        driver.setUpdateTime(LocalDateTime.now());
                        driverUserService.updateById(driver);

                        log.info("司机 {} 从等级 {} 晋升到等级 {}，累计里程：{}，累计POS：{}，质素评分：{}，月出勤：{}",
                                driver.getId(), currentLevel, nextLevel.getLevel(), totalMileage, totalPosAmount,
                                avgQualityScore, monthlyShifts);
                        promotionCount.incrementAndGet();
                    }

                } catch (Exception e) {
                    log.error("处理司机 {} 的等级晋升失败: {}", driver.getId(), e.getMessage(), e);
                    errorMessage.append("司机ID: ").append(driver.getId()).append("，").append(e.getMessage()).append("；");
                }
            }

            log.info("司机等级晋升任务执行完成，检查: {} 个司机，晋升: {} 个", checkCount.get(), promotionCount.get());

            String finalErrorMessage = errorMessage.length() > 0 ? errorMessage.toString() : null;
            if (finalErrorMessage != null) {
                return TaskResult.failure("部分司机等级晋升处理失败，检查: " + checkCount.get() + "，晋升: " + promotionCount.get() + "，错误: " + finalErrorMessage,
                        null, null, System.currentTimeMillis() - startTime, null);
            } else {
                return TaskResult.success("司机等级晋升任务执行成功，检查: " + checkCount.get() + "，晋升: " + promotionCount.get(),
                        null, null, System.currentTimeMillis() - startTime);
            }

        } catch (Exception e) {
            log.error("执行司机等级晋升任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(),
                    null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    @Override
    public String getTaskType() {
        return "DRIVER_LEVEL_PROMOTION";
    }
}