package com.dr.driver.service.schedule.executor;

import com.dr.driver.common.common.enums.RwbTransactionTypeEnum;
import com.dr.driver.service.entity.DriverRwbSummary;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.entity.VehicleCharge;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.DriverRwbSummaryService;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.VehicleChargeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 换电奖励RWB产出定时任务执行器
 * 直接查询rwb_settle_status=0的充电记录，计算RWB产出
 * 计算公式：换电奖励 = 换电次数 × 单次奖励RWB
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RwbBatterySwapOutputTaskExecutor implements TaskExecutor {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // 默认配置值
    private static final int DEFAULT_BATTERY_SWAP_REWARD = 5; // 单次换电奖励RWB

    private final DriverUserService driverUserService;
    private final VehicleChargeService vehicleChargeService;
    private final DriverRwbSummaryService rwbSummaryService;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();

        try {
            // 查询rwb_settle_status=0的数据（排除今天）
            LocalDate today = LocalDate.now();
            List<VehicleCharge> pendingCharges = vehicleChargeService.lambdaQuery()
                    .eq(VehicleCharge::getRwbSettleStatus, 0)
                    .ne(VehicleCharge::getChargeDate, today.toString())
                    .list();

            if (pendingCharges == null || pendingCharges.isEmpty()) {
                return TaskResult.success("没有需要计算RWB的换电记录", null, null, System.currentTimeMillis() - startTime);
            }

            log.info("待计算换电奖励RWB的记录数量: {}", pendingCharges.size());

            // 第一步：匹配driver_id（对于driver_id为null的记录）
            int matchedCount = 0;
            int notMatchedCount = 0;
            for (VehicleCharge charge : pendingCharges) {
                if (charge.getDriverId() == null && charge.getPhone() != null) {
                    DriverUser driver = driverUserService.getByPhone(charge.getPhone());
                    if (driver != null) {
                        charge.setDriverId(driver.getId());
                        matchedCount++;
                    } else {
                        // 未匹配到司机，设置状态为2
                        charge.setRwbSettleStatus(2);
                        notMatchedCount++;
                    }
                }
            }
            if (matchedCount > 0 || notMatchedCount > 0) {
                vehicleChargeService.updateBatchById(pendingCharges);
                log.info("通过手机号匹配driver_id: {}条, 未匹配: {}条", matchedCount, notMatchedCount);
            }

            // 过滤掉driver_id仍然为null的记录
            List<VehicleCharge> validCharges = pendingCharges.stream()
                    .filter(c -> c.getDriverId() != null)
                    .collect(Collectors.toList());

            if (validCharges.isEmpty()) {
                return TaskResult.success("没有有效的换电记录（driver_id为空）", null, null, System.currentTimeMillis() - startTime);
            }

            // 按driver_id分组
            Map<Long, List<VehicleCharge>> chargesByDriver = validCharges.stream()
                    .collect(Collectors.groupingBy(VehicleCharge::getDriverId));

            int successCount = 0;
            int failCount = 0;

            for (Map.Entry<Long, List<VehicleCharge>> entry : chargesByDriver.entrySet()) {
                try {
                    Long driverId = entry.getKey();
                    List<VehicleCharge> charges = entry.getValue();

                    // 按日期分组
                    Map<String, List<VehicleCharge>> chargesByDate = charges.stream()
                            .collect(Collectors.groupingBy(c -> c.getChargeDate()));

                    // 处理每个日期
                    for (Map.Entry<String, List<VehicleCharge>> dateEntry : chargesByDate.entrySet()) {
                        try {
                            String calculateDate = dateEntry.getKey();
                            List<VehicleCharge> dayCharges = dateEntry.getValue();

                            // 统计换电次数和充电次数（只有换电有RWB奖励）
                            int swapCount = 0;
                            int chargeCount = 0;
                            for (VehicleCharge c : dayCharges) {
                                if (c.getType() != null) {
                                    if (c.getType() == 2) {
                                        swapCount++;
                                    } else if (c.getType() == 1) {
                                        chargeCount++;
                                    }
                                }
                            }

                            // 无论是否有换电，都更新状态为已计算
                            if (swapCount == 0) {
                                // 没有换电，跳过但更新状态
                                updateRwbSettleStatus(dayCharges);
                                continue;
                            }

                            // 计算换电奖励RWB
                            BigDecimal batterySwapRewardRwb = BigDecimal.valueOf((long) swapCount * DEFAULT_BATTERY_SWAP_REWARD);

                            log.info("司机 {} 日期 {} 换电奖励RWB: 换电次数={}, 单次奖励={}, RWB={}",
                                    driverId, calculateDate, swapCount, DEFAULT_BATTERY_SWAP_REWARD, batterySwapRewardRwb);

                            // 查询或创建driver_rwb_summary
                            DriverRwbSummary summary = rwbSummaryService.getByDriverIdAndDate(driverId, calculateDate);
                            if (summary == null) {
                                summary = createRwbSummary(driverId, calculateDate);
                            }

                            // 更新driver_rwb_summary（只有换电有RWB奖励）
                            summary.setSwapCount(swapCount);
                            summary.setChargeCount(chargeCount);
                            summary.setBatterySwapRewardRwb(batterySwapRewardRwb.intValue());
                            summary.setUpdateTime(LocalDateTime.now());

                            // 累加总产出RWB
                            BigDecimal existingTotal = summary.getTotalOutputRwb() != null ? summary.getTotalOutputRwb() : BigDecimal.ZERO;
                            summary.setTotalOutputRwb(existingTotal.add(batterySwapRewardRwb));

                            // 累加总收入RWB
                            BigDecimal existingIncome = summary.getTotalIncomeRwb() != null ? summary.getTotalIncomeRwb() : BigDecimal.ZERO;
                            summary.setTotalIncomeRwb(existingIncome.add(batterySwapRewardRwb));

                            // 累加已同步RWB
                            BigDecimal existingSynced = summary.getSyncedRwbBalance() != null ? summary.getSyncedRwbBalance() : BigDecimal.ZERO;
                            summary.setSyncedRwbBalance(existingSynced.add(batterySwapRewardRwb));

                            rwbSummaryService.saveOrUpdate(summary);

                            // 更新rwb_settle_status=1
                            updateRwbSettleStatus(dayCharges);

                            // 同步RWB到用户钱包
                            if (batterySwapRewardRwb.compareTo(BigDecimal.ZERO) > 0) {
                                driverUserService.additionRwbToUserBalance(
                                        driverId,
                                        batterySwapRewardRwb,
                                        RwbTransactionTypeEnum.BATTERY_SWAP_OUTPUT.getCode(),
                                        calculateDate,
                                        RwbTransactionTypeEnum.BATTERY_SWAP_OUTPUT.getMessage()
                                );
                                log.info("司机 {} 日期 {} 换电奖励RWB已同步到钱包: {}", driverId, calculateDate, batterySwapRewardRwb);
                            }

                            successCount++;

                        } catch (Exception e) {
                            failCount++;
                            log.error("处理司机 {} 的换电数据失败: {}", entry.getKey(), e.getMessage(), e);
                        }
                    }

                } catch (Exception e) {
                    failCount++;
                    log.error("处理司机 {} 的换电奖励RWB产出计算失败: {}", entry.getKey(), e.getMessage(), e);
                }
            }

            return buildResult(successCount, failCount, startTime);
        } catch (Exception e) {
            log.error("执行换电奖励RWB产出计算任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(), null, null, System.currentTimeMillis() - startTime, e);
        }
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
     * 更新RWB结算状态为已计算
     */
    private void updateRwbSettleStatus(List<VehicleCharge> charges) {
        try {
            if (charges != null && !charges.isEmpty()) {
                for (VehicleCharge charge : charges) {
                    charge.setRwbSettleStatus(1);
                }
                vehicleChargeService.updateBatchById(charges);
                log.info("换电记录RWB结算状态已更新为1, 更新{}条", charges.size());
            }
        } catch (Exception e) {
            log.warn("更新换电记录RWB结算状态失败: {}", e.getMessage());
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
        return "RWB_BATTERY_SWAP_OUTPUT";
    }
}