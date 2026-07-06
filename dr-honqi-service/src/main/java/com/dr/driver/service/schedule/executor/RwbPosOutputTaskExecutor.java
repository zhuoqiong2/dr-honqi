package com.dr.driver.service.schedule.executor;

import com.dr.driver.common.common.enums.RwbTransactionTypeEnum;
import com.dr.driver.service.entity.DriverLevelConfig;
import com.dr.driver.service.entity.DriverQualityCoefficientConfig;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.DriverLevelConfigService;
import com.dr.driver.service.service.DriverQualityCoefficientConfigService;
import com.dr.driver.service.service.DriverRwbSummaryService;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.entity.DriverVehicleOrderEventDetail;
import com.dr.driver.service.entity.DriverRwbSummary;
import com.dr.driver.service.service.DriverVehicleOrderEventDetailService;
import com.dr.driver.service.service.DriverQualityScoreSummaryService;
import com.dr.driver.service.entity.DriverQualityScoreSummary;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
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
 * POS挖矿RWB产出定时任务执行器
 * 直接查询pos_settle_status=1的事件明细，计算RWB产出
 * 计算公式：POS交易挖矿 = POS交易额 × 返佣比例 × 等级倍率 × 质素系数
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RwbPosOutputTaskExecutor implements TaskExecutor {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // 默认配置值
    private static final BigDecimal DEFAULT_POS_COMMISSION_RATE = new BigDecimal("0.02"); // 交易返佣比例 2%

    private final DriverUserService driverUserService;
    private final DriverVehicleOrderEventDetailService driverVehicleOrderEventDetailService;
    private final DriverRwbSummaryService rwbSummaryService;
    private final DriverQualityScoreSummaryService qualityScoreSummaryService;
    private final DriverLevelConfigService levelConfigService;
    private final DriverQualityCoefficientConfigService qualityCoefficientConfigService;
    private final RedissonClient redissonClient;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();

        try {
            // ========== 补偿逻辑：处理漏算的数据 ==========
            // 查询状态=2但pos_mining_rwb=0或null的记录，重新计算
            int compensateCount = compensateMissingPosMining();
            log.info("补偿漏算数据完成，处理{}条记录", compensateCount);

            // 直接查询所有pos_settle_status=1的数据（排除今天）
            LocalDate today = LocalDate.now();
            List<DriverVehicleOrderEventDetail> pendingDetails = driverVehicleOrderEventDetailService.lambdaQuery()
                    .eq(DriverVehicleOrderEventDetail::getPosSettleStatus, 1)
                    .ne(DriverVehicleOrderEventDetail::getSplitDate, today)
                    .list();

            if (pendingDetails == null || pendingDetails.isEmpty()) {
                return TaskResult.success("没有需要计算RWB的POS数据", null, null, System.currentTimeMillis() - startTime);
            }

            log.info("待计算POS挖矿RWB的事件明细数量: {}", pendingDetails.size());

            // 按driver_id + split_date分组
            Map<Long, List<DriverVehicleOrderEventDetail>> detailsByDriver = pendingDetails.stream()
                    .collect(Collectors.groupingBy(DriverVehicleOrderEventDetail::getDriverId));

            int successCount = 0;
            int failCount = 0;

            for (Map.Entry<Long, List<DriverVehicleOrderEventDetail>> entry : detailsByDriver.entrySet()) {
                try {
                    Long driverId = entry.getKey();
                    List<DriverVehicleOrderEventDetail> details = entry.getValue();

                    // 获取该司机的所有日期的POS数据
                    Map<String, List<DriverVehicleOrderEventDetail>> detailsByDate = details.stream()
                            .collect(Collectors.groupingBy(d -> d.getSplitDate().format(DATE_FORMATTER)));

                    // 处理每个日期
                    for (Map.Entry<String, List<DriverVehicleOrderEventDetail>> dateEntry : detailsByDate.entrySet()) {
                        try {
                            String calculateDate = dateEntry.getKey();
                            List<DriverVehicleOrderEventDetail> dayDetails = dateEntry.getValue();

                            // 累加POS金额和笔数，获取开始和结束时间
                            BigDecimal totalPosAmount = BigDecimal.ZERO;
                            int totalPosCount = 0;
                            LocalDateTime minStartTime = null;
                            LocalDateTime maxEndTime = null;
                            for (DriverVehicleOrderEventDetail d : dayDetails) {
                                if (d.getPosAmount() != null) {
                                    totalPosAmount = totalPosAmount.add(d.getPosAmount());
                                }
                                if (d.getPosCount() != null) {
                                    totalPosCount += d.getPosCount();
                                }
                                // 获取该批次数据的开始和结束时间
                                if (d.getStartTime() != null && (minStartTime == null || d.getStartTime().isBefore(minStartTime))) {
                                    minStartTime = d.getStartTime();
                                }
                                if (d.getEndTime() != null && (maxEndTime == null || d.getEndTime().isAfter(maxEndTime))) {
                                    maxEndTime = d.getEndTime();
                                }
                            }

                            if (totalPosAmount.compareTo(BigDecimal.ZERO) <= 0) {
                                // POS金额为0，跳过但更新状态
                                updatePosSettleStatus(dayDetails);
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
                            BigDecimal levelMultiplier = getLevelMultiplier(level);

                            // 获取质素系数（如果未匹配到素质评分则跳过不计算）
                            BigDecimal qualityCoefficient = getQualityCoefficient(driverId, calculateDate);
                            if (qualityCoefficient == null) {
                                // 没有素质评分，跳过不计算
                                log.info("司机 {} 日期 {} 无素质评分，跳过计算", driverId, calculateDate);
                                continue;
                            }

                            // 计算POS挖矿RWB
                            BigDecimal posMiningRwb = totalPosAmount.multiply(DEFAULT_POS_COMMISSION_RATE)
                                    .multiply(levelMultiplier)
                                    .multiply(qualityCoefficient)
                                    .setScale(0, RoundingMode.HALF_UP);

                            log.info("司机 {} 日期 {} POS挖矿RWB: POS金额={}, 返佣比例={}, 等级倍率={}, 质素系数={}, RWB={}",
                                    driverId, calculateDate, totalPosAmount, DEFAULT_POS_COMMISSION_RATE,
                                    levelMultiplier, qualityCoefficient, posMiningRwb);

                            // 获取分布式锁，防止多实例并发执行
                            String lockKey = "rwb_pos_output_lock:" + driverId + ":" + calculateDate;
                            RLock lock = redissonClient.getLock(lockKey);
                            boolean locked = false;
                            try {
                                // 尝试获取锁，最多等待1秒，锁持有5分钟
                                locked = lock.tryLock(1, 300, java.util.concurrent.TimeUnit.SECONDS);
                                if (!locked) {
                                    log.warn("司机 {} 日期 {} 获取锁失败，跳过", driverId, calculateDate);
                                    continue;
                                }

                                // 先更新pos_settle_status=2，确保幂等性（即使后续计算失败，也不会重复计算）
                                updatePosSettleStatus(dayDetails);

                                // 查询或创建driver_rwb_summary
                                DriverRwbSummary summary = rwbSummaryService.getByDriverIdAndDate(driverId, calculateDate);
                                if (summary == null) {
                                    summary = createRwbSummary(driverId, calculateDate);
                                }

                                // 检查是否已计算过该笔RWB（通过posAmount判断，避免重复累加）
                                BigDecimal existingPosAmount = summary.getPosAmount() != null ? summary.getPosAmount() : BigDecimal.ZERO;
                                if (existingPosAmount.compareTo(BigDecimal.ZERO) > 0) {
                                    // 已存在POS金额，说明已计算过，跳过
                                    log.info("司机 {} 日期 {} 已计算过POS挖矿RWB，跳过", driverId, calculateDate);
                                    continue;
                                }

                                // 更新driver_rwb_summary（累加 POS金额、次数、POS挖矿RWB，时间取 min/max）
                                summary.setPosAmount(existingPosAmount.add(totalPosAmount));

                                Integer existingPosCount = summary.getPosCount() != null ? summary.getPosCount() : 0;
                                summary.setPosCount(existingPosCount + totalPosCount);

                                BigDecimal existingPosMiningRwb = summary.getPosMiningRwb() != null ? BigDecimal.valueOf(summary.getPosMiningRwb()) : BigDecimal.ZERO;
                                summary.setPosMiningRwb(existingPosMiningRwb.add(posMiningRwb).intValue());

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
                                summary.setTotalOutputRwb(existingTotal.add(posMiningRwb));

                                // 累加总收入RWB
                                BigDecimal existingIncome = summary.getTotalIncomeRwb() != null ? summary.getTotalIncomeRwb() : BigDecimal.ZERO;
                                summary.setTotalIncomeRwb(existingIncome.add(posMiningRwb));

                                // 累加已同步RWB
                                BigDecimal existingSynced = summary.getSyncedRwbBalance() != null ? summary.getSyncedRwbBalance() : BigDecimal.ZERO;
                                summary.setSyncedRwbBalance(existingSynced.add(posMiningRwb));

                                rwbSummaryService.saveOrUpdate(summary);

                                // 同步RWB到用户钱包
                                if (posMiningRwb.compareTo(BigDecimal.ZERO) > 0) {
                                    driverUserService.additionRwbToUserBalance(
                                            driverId,
                                            posMiningRwb,
                                            RwbTransactionTypeEnum.POS_OUTPUT.getCode(),
                                            calculateDate,
                                            RwbTransactionTypeEnum.POS_OUTPUT.getMessage()
                                    );
                                    log.info("司机 {} 日期 {} POS挖矿RWB已同步到钱包: {}", driverId, calculateDate, posMiningRwb);
                                }

                                successCount++;
                            } catch (InterruptedException e) {
                                Thread.currentThread().interrupt();
                                log.error("获取锁被中断: {}", e.getMessage());
                            } finally {
                                if (locked && lock.isHeldByCurrentThread()) {
                                    lock.unlock();
                                }
                            }

                        } catch (Exception e) {
                            failCount++;
                            log.error("处理司机 {} 的POS数据失败: {}", entry.getKey(), e.getMessage(), e);
                        }
                    }

                } catch (Exception e) {
                    failCount++;
                    log.error("处理司机 {} 的POS挖矿RWB产出计算失败: {}", entry.getKey(), e.getMessage(), e);
                }
            }

            return buildResult(successCount, failCount, startTime);
        } catch (Exception e) {
            log.error("执行POS挖矿RWB产出计算任务失败: {}", e.getMessage(), e);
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

    private BigDecimal getLevelMultiplier(Integer level) {
        if (level == null) {
            return new BigDecimal("1.00");
        }
        DriverLevelConfig config = levelConfigService.getByLevel(level);
        if (config != null && config.getLevelMultiplier() != null) {
            return config.getLevelMultiplier();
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
     * 更新POS结算状态为已结算
     */
    private void updatePosSettleStatus(List<DriverVehicleOrderEventDetail> details) {
        try {
            if (details != null && !details.isEmpty()) {
                for (DriverVehicleOrderEventDetail detail : details) {
                    detail.setPosSettleStatus(2);
                }
                driverVehicleOrderEventDetailService.updateBatchById(details);
                log.info("POS结算状态已更新为2, 更新{}条", details.size());
            }
        } catch (Exception e) {
            log.warn("更新POS结算状态失败: {}", e.getMessage());
        }
    }

    /**
     * 补偿逻辑：处理漏算的数据
     * 查询状态=2但pos_mining_rwb=0或null的记录，重新计算RWB
     */
    private int compensateMissingPosMining() {
        int count = 0;
        try {
            // 查询pos_settle_status=2的明细记录
            LocalDate today = LocalDate.now();
            List<DriverVehicleOrderEventDetail> settledDetails = driverVehicleOrderEventDetailService.lambdaQuery()
                    .eq(DriverVehicleOrderEventDetail::getPosSettleStatus, 2)
                    .ne(DriverVehicleOrderEventDetail::getSplitDate, today)
                    .list();

            if (settledDetails == null || settledDetails.isEmpty()) {
                return 0;
            }

            // 按driver_id + split_date分组
            Map<String, List<DriverVehicleOrderEventDetail>> detailsByKey = settledDetails.stream()
                    .collect(Collectors.groupingBy(d -> d.getDriverId() + "_" + d.getSplitDate().format(DATE_FORMATTER)));

            for (Map.Entry<String, List<DriverVehicleOrderEventDetail>> entry : detailsByKey.entrySet()) {
                try {
                    String[] parts = entry.getKey().split("_");
                    Long driverId = Long.parseLong(parts[0]);
                    String calculateDate = parts[1];
                    List<DriverVehicleOrderEventDetail> dayDetails = entry.getValue();

                    // 检查该日期的RWB是否已计算
                    DriverRwbSummary summary = rwbSummaryService.getByDriverIdAndDate(driverId, calculateDate);
                    if (summary == null || summary.getPosMiningRwb() == null || summary.getPosMiningRwb() == 0) {
                        // 需要重新计算
                        log.info("发现漏算数据: driverId={}, date={}, 重新计算", driverId, calculateDate);

                        // 累加POS金额
                        BigDecimal totalPosAmount = BigDecimal.ZERO;
                        int totalPosCount = 0;
                        LocalDateTime minStartTime = null;
                        LocalDateTime maxEndTime = null;
                        for (DriverVehicleOrderEventDetail d : dayDetails) {
                            if (d.getPosAmount() != null) {
                                totalPosAmount = totalPosAmount.add(d.getPosAmount());
                            }
                            if (d.getPosCount() != null) {
                                totalPosCount += d.getPosCount();
                            }
                            if (d.getStartTime() != null && (minStartTime == null || d.getStartTime().isBefore(minStartTime))) {
                                minStartTime = d.getStartTime();
                            }
                            if (d.getEndTime() != null && (maxEndTime == null || d.getEndTime().isAfter(maxEndTime))) {
                                maxEndTime = d.getEndTime();
                            }
                        }

                        if (totalPosAmount.compareTo(BigDecimal.ZERO) <= 0) {
                            continue;
                        }

                        // 获取等级和质素系数
                        DriverUser driver = driverUserService.getById(driverId);
                        if (driver == null) {
                            continue;
                        }
                        BigDecimal levelMultiplier = getLevelMultiplier(driver.getLevel());
                        BigDecimal qualityCoefficient = getQualityCoefficient(driverId, calculateDate);
                        if (qualityCoefficient == null) {
                            continue;
                        }

                        // 计算RWB
                        BigDecimal posMiningRwb = totalPosAmount.multiply(DEFAULT_POS_COMMISSION_RATE)
                                .multiply(levelMultiplier)
                                .multiply(qualityCoefficient)
                                .setScale(0, RoundingMode.HALF_UP);

                        // 创建或更新summary
                        if (summary == null) {
                            summary = createRwbSummary(driverId, calculateDate);
                        }

                        summary.setPosAmount(totalPosAmount);
                        summary.setPosCount(totalPosCount);
                        summary.setPosMiningRwb(posMiningRwb.intValue());
                        summary.setCalcStartTime(minStartTime);
                        summary.setCalcEndTime(maxEndTime);
                        summary.setUpdateTime(LocalDateTime.now());

                        BigDecimal existingTotal = summary.getTotalOutputRwb() != null ? summary.getTotalOutputRwb() : BigDecimal.ZERO;
                        summary.setTotalOutputRwb(existingTotal.add(posMiningRwb));

                        BigDecimal existingIncome = summary.getTotalIncomeRwb() != null ? summary.getTotalIncomeRwb() : BigDecimal.ZERO;
                        summary.setTotalIncomeRwb(existingIncome.add(posMiningRwb));

                        BigDecimal existingSynced = summary.getSyncedRwbBalance() != null ? summary.getSyncedRwbBalance() : BigDecimal.ZERO;
                        summary.setSyncedRwbBalance(existingSynced.add(posMiningRwb));

                        rwbSummaryService.saveOrUpdate(summary);

                        // 同步到钱包
                        if (posMiningRwb.compareTo(BigDecimal.ZERO) > 0) {
                            driverUserService.additionRwbToUserBalance(
                                    driverId,
                                    posMiningRwb,
                                    RwbTransactionTypeEnum.POS_OUTPUT.getCode(),
                                    calculateDate,
                                    RwbTransactionTypeEnum.POS_OUTPUT.getMessage()
                            );
                        }

                        count++;
                        log.info("补偿完成: driverId={}, date={}, posMiningRwb={}", driverId, calculateDate, posMiningRwb);
                    }
                } catch (Exception e) {
                    log.error("补偿处理失败: key={}, error={}", entry.getKey(), e.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("补偿逻辑执行失败: {}", e.getMessage(), e);
        }
        return count;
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
        return "RWB_POS_OUTPUT";
    }
}