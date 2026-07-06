package com.dr.driver.service.schedule.executor;

import com.dr.driver.common.common.enums.RwbTransactionTypeEnum;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.entity.DriverVehicleOrderEventDetail;
import com.dr.driver.service.entity.DriverQualityCoefficientConfig;
import com.dr.driver.service.entity.DriverQualityScoreSummary;
import com.dr.driver.service.entity.DriverRwbSummary;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.entity.DriverLevelConfig;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.DriverRwbSummaryService;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.DriverVehicleOrderEventDetailService;
import com.dr.driver.service.service.DriverLevelConfigService;
import com.dr.driver.service.service.DriverQualityScoreSummaryService;
import com.dr.driver.service.service.DriverQualityCoefficientConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 里程挖矿RWB产出定时任务执行器
 * 直接查询daily_settle_status=1的事件明细，计算RWB产出
 * 计算公式：里程挖矿 = 里程 × 单位里程RWB × 等级倍率 × 质素系数
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RwbMileageOutputTaskExecutor implements TaskExecutor {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // 默认配置值
    private static final BigDecimal DEFAULT_MILEAGE_RWB_RATE = new BigDecimal("0.30"); // 基础单位里程RWB

    private final DriverUserService driverUserService;
    private final DriverVehicleOrderEventDetailService driverVehicleOrderEventDetailService;
    private final DriverRwbSummaryService rwbSummaryService;
    private final DriverLevelConfigService levelConfigService;
    private final DriverQualityScoreSummaryService qualityScoreSummaryService;
    private final DriverQualityCoefficientConfigService qualityCoefficientConfigService;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();

        try {
            // 直接查询所有daily_settle_status=1的数据（排除今天）
            LocalDate today = LocalDate.now();
            List<DriverVehicleOrderEventDetail> pendingDetails = driverVehicleOrderEventDetailService.lambdaQuery()
                    .eq(DriverVehicleOrderEventDetail::getDailySettleStatus, 1)
                    .ne(DriverVehicleOrderEventDetail::getSplitDate, today)
                    .list();

            if (pendingDetails == null || pendingDetails.isEmpty()) {
                return TaskResult.success("没有需要计算RWB的里程数据", null, null, System.currentTimeMillis() - startTime);
            }

            log.info("待计算里程挖矿RWB的事件明细数量: {}", pendingDetails.size());

            // 按driver_id分组
            Map<Long, List<DriverVehicleOrderEventDetail>> detailsByDriver = pendingDetails.stream()
                    .collect(Collectors.groupingBy(DriverVehicleOrderEventDetail::getDriverId));

            int successCount = 0;
            int failCount = 0;

            for (Map.Entry<Long, List<DriverVehicleOrderEventDetail>> entry : detailsByDriver.entrySet()) {
                try {
                    Long driverId = entry.getKey();
                    List<DriverVehicleOrderEventDetail> details = entry.getValue();

                    // 获取该司机的所有日期的里程数据
                    Map<String, List<DriverVehicleOrderEventDetail>> detailsByDate = details.stream()
                            .collect(Collectors.groupingBy(d -> d.getSplitDate().format(DATE_FORMATTER)));

                    // 处理每个日期
                    for (Map.Entry<String, List<DriverVehicleOrderEventDetail>> dateEntry : detailsByDate.entrySet()) {
                        try {
                            String calculateDate = dateEntry.getKey();
                            List<DriverVehicleOrderEventDetail> dayDetails = dateEntry.getValue();

                            // 累加里程，获取开始和结束时间
                            BigDecimal totalMileage = BigDecimal.ZERO;
                            LocalDateTime minStartTime = null;
                            LocalDateTime maxEndTime = null;
                            for (DriverVehicleOrderEventDetail d : dayDetails) {
                                if (d.getSplitMileage() != null) {
                                    totalMileage = totalMileage.add(d.getSplitMileage());
                                }
                                // 获取该批次数据的开始和结束时间
                                if (d.getStartTime() != null && (minStartTime == null || d.getStartTime().isBefore(minStartTime))) {
                                    minStartTime = d.getStartTime();
                                }
                                if (d.getEndTime() != null && (maxEndTime == null || d.getEndTime().isAfter(maxEndTime))) {
                                    maxEndTime = d.getEndTime();
                                }
                            }

                            if (totalMileage.compareTo(BigDecimal.ZERO) <= 0) {
                                // 里程为0，跳过但更新状态
                                updateDailySettleStatus(dayDetails);
                                continue;
                            }

                            // 获取司机信息
                            DriverUser driver = driverUserService.getById(driverId);
                            if (driver == null) {
                                log.warn("司机 {} 不存在，跳过", driverId);
                                continue;
                            }

                            // 获取等级配置
                            Integer level = driver.getLevel();
                            DriverLevelConfig levelConfig = levelConfigService.getByLevel(level);
                            BigDecimal levelMultiplier = getLevelMultiplier(levelConfig);

                            // 获取单位里程RWB
                            BigDecimal mileageRwbRate = DEFAULT_MILEAGE_RWB_RATE;
                            if (levelConfig != null && levelConfig.getMileageRwbRate() != null) {
                                mileageRwbRate = levelConfig.getMileageRwbRate();
                            }

                            // 获取质素系数（如果未匹配到素质评分则跳过不计算）
                            BigDecimal qualityCoefficient = getQualityCoefficient(driverId, calculateDate);
                            if (qualityCoefficient == null) {
                                // 没有素质评分，跳过不计算
                                log.info("司机 {} 日期 {} 无素质评分，跳过计算", driverId, calculateDate);
                                continue;
                            }

                            // 计算里程挖矿RWB
                            BigDecimal mileageMiningRwb = totalMileage.multiply(mileageRwbRate)
                                    .multiply(levelMultiplier)
                                    .multiply(qualityCoefficient)
                                    .setScale(0, RoundingMode.HALF_UP);

                            log.info("司机 {} 日期 {} 里程挖矿RWB: 里程={}, 单位RWB={}, 等级倍率={}, 质素系数={}, RWB={}",
                                    driverId, calculateDate, totalMileage, mileageRwbRate, levelMultiplier, qualityCoefficient, mileageMiningRwb);

                            // 查询或创建driver_rwb_summary
                            DriverRwbSummary summary = rwbSummaryService.getByDriverIdAndDate(driverId, calculateDate);
                            if (summary == null) {
                                summary = createRwbSummary(driverId, calculateDate);
                            }

                            // 更新driver_rwb_summary（累加 mileage，里程挖矿RWB，时间取 min/max）
                            BigDecimal existingMileage = summary.getMileage() != null ? summary.getMileage() : BigDecimal.ZERO;
                            summary.setMileage(existingMileage.add(totalMileage));

                            BigDecimal existingMileageRwb = summary.getMileageMiningRwb() != null ? BigDecimal.valueOf(summary.getMileageMiningRwb()) : BigDecimal.ZERO;
                            summary.setMileageMiningRwb(existingMileageRwb.add(mileageMiningRwb).intValue());

                            // calcStartTime 取最小值
                            LocalDateTime existingStartTime = summary.getCalcStartTime();
                            if (existingStartTime == null || (minStartTime != null && minStartTime.isBefore(existingStartTime))) {
                                summary.setCalcStartTime(minStartTime);
                            }
                            // calcEndTime 取最大值
                            LocalDateTime existingEndTime = summary.getCalcEndTime();
                            if (existingEndTime == null || (maxEndTime != null && maxEndTime.isAfter(existingEndTime))) {
                                summary.setCalcEndTime(maxEndTime);
                            }

                            summary.setUpdateTime(LocalDateTime.now());

                            // 累加总产出RWB
                            BigDecimal existingTotal = summary.getTotalOutputRwb() != null ? summary.getTotalOutputRwb() : BigDecimal.ZERO;
                            summary.setTotalOutputRwb(existingTotal.add(mileageMiningRwb));

                            // 累加总收入RWB
                            BigDecimal existingIncome = summary.getTotalIncomeRwb() != null ? summary.getTotalIncomeRwb() : BigDecimal.ZERO;
                            summary.setTotalIncomeRwb(existingIncome.add(mileageMiningRwb));

                            // 累加已同步RWB到用户钱包
                            BigDecimal existingSynced = summary.getSyncedRwbBalance() != null ? summary.getSyncedRwbBalance() : BigDecimal.ZERO;
                            summary.setSyncedRwbBalance(existingSynced.add(mileageMiningRwb));

                            rwbSummaryService.saveOrUpdate(summary);

                            // 更新daily_settle_status=2
                            updateDailySettleStatus(dayDetails);

                            // 同步RWB到用户钱包
                            if (mileageMiningRwb.compareTo(BigDecimal.ZERO) > 0) {
                                driverUserService.additionRwbToUserBalance(
                                        driverId,
                                        mileageMiningRwb,
                                        RwbTransactionTypeEnum.MILEAGE_OUTPUT.getCode(),
                                        calculateDate,
                                        RwbTransactionTypeEnum.MILEAGE_OUTPUT.getMessage()
                                );
                                log.info("司机 {} 日期 {} 里程挖矿RWB已同步到钱包: {}", driverId, calculateDate, mileageMiningRwb);
                            }

                            successCount++;

                        } catch (Exception e) {
                            failCount++;
                            log.error("处理司机 {} 的里程数据失败: {}", entry.getKey(), e.getMessage(), e);
                        }
                    }

                } catch (Exception e) {
                    failCount++;
                    log.error("处理司机 {} 的里程挖矿RWB产出计算失败: {}", entry.getKey(), e.getMessage(), e);
                }
            }

            return buildResult(successCount, failCount, startTime);
        } catch (Exception e) {
            log.error("执行里程挖矿RWB产出计算任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(), null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    /**
     * 获取质素系数（从数据库获取）
     */
    private BigDecimal getQualityCoefficient(Long driverId, String calculateDate) {
        try {
            DriverQualityScoreSummary qualitySummary = qualityScoreSummaryService.getByDriverIdAndDate(driverId, calculateDate);
            if (qualitySummary == null || qualitySummary.getTotalQualityScore() == null) {
                return null;
            }
            BigDecimal score = qualitySummary.getTotalQualityScore();
            DriverQualityCoefficientConfig config = qualityCoefficientConfigService.getByScore(score);
            if (config != null && config.getCoefficient() != null) {
                return config.getCoefficient();
            }
            return new BigDecimal("1.00");
        } catch (Exception e) {
            log.warn("获取质素系数失败: driverId={}, date={}, error={}", driverId, calculateDate, e.getMessage());
            return null;
        }
    }

    private BigDecimal getLevelMultiplier(DriverLevelConfig levelConfig) {
        if (levelConfig == null) {
            return new BigDecimal("1.00");
        }
        if (levelConfig.getLevelMultiplier() != null) {
            return levelConfig.getLevelMultiplier();
        }
        return new BigDecimal("1.00");
    }

    /**
     * 创建RwbSummary记录
     */
    private DriverRwbSummary createRwbSummary(Long driverId, String calculateDate) {
        DriverRwbSummary summary = new DriverRwbSummary();
        summary.setDriverId(driverId);
        summary.setCalculateDate(calculateDate);
        // 从driver_user表获取用户名和电话
        DriverUser driver = driverUserService.getById(driverId);
        if (driver != null) {
            summary.setDriverName(driver.getUsername() != null ? driver.getUsername() : "");
            summary.setDriverPhone(driver.getPhone() != null ? driver.getPhone() : "");
        }
        summary.setMileage(BigDecimal.ZERO);
        summary.setWorkCount(0);
        summary.setChargeCount(0);
        summary.setPosAmount(BigDecimal.ZERO);
        summary.setSwapCount(0);
        summary.setMileageMiningRwb(0);
        summary.setPosMiningRwb(0);
        summary.setBatterySwapRewardRwb(0);
        summary.setAchievementRewardRwb(0);
        summary.setTotalOutputRwb(BigDecimal.ZERO);
        summary.setTotalIncomeRwb(BigDecimal.ZERO);
        summary.setLevelMultiplier(BigDecimal.ONE);
        summary.setQualityCoefficient(BigDecimal.ONE);
        summary.setContinuousSafeMileage(BigDecimal.ZERO);
        summary.setCreateTime(LocalDateTime.now());
        summary.setUpdateTime(LocalDateTime.now());
        return summary;
    }

    /**
     * 更新里程结算状态为已结算
     */
    private void updateDailySettleStatus(List<DriverVehicleOrderEventDetail> details) {
        try {
            if (details != null && !details.isEmpty()) {
                for (DriverVehicleOrderEventDetail detail : details) {
                    detail.setDailySettleStatus(2);  // 已计算RWB
                }
                driverVehicleOrderEventDetailService.updateBatchById(details);
                log.info("里程结算状态已更新为2, 更新{}条", details.size());
            }
        } catch (Exception e) {
            log.warn("更新里程结算状态失败: {}", e.getMessage());
        }
    }

    private TaskResult buildResult(int successCount, int failCount, long startTime) {
        if (failCount > 0) {
            return TaskResult.failure("部分失败，成功:" + successCount + "，失败:" + failCount,
                    null, null, System.currentTimeMillis() - startTime, null);
        }
        return TaskResult.success("全部成功，数量:" + successCount, null, null, System.currentTimeMillis() - startTime);
    }

    @Override
    public String getTaskType() {
        return "RWB_MILEAGE_OUTPUT";
    }
}