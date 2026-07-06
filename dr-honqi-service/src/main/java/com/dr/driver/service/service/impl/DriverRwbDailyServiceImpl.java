package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.common.common.util.RedissonLuaDistributedLockUtil;
import com.dr.driver.common.common.constant.SysDictCodeConstant;
import com.dr.driver.service.service.SysDictService;
import com.dr.driver.service.entity.*;
import com.dr.driver.service.mapper.AchievementProgressMapper;
import com.dr.driver.service.mapper.DriverRwbDailyMapper;
import com.dr.driver.service.mapper.DriverVehicleOrderAlarmDetailMapper;
import com.dr.driver.service.mapper.DriverVehicleOrderMapper;
import com.dr.driver.service.mapper.VehicleChargeMapper;
import com.dr.driver.service.service.AchievementConfigService;
import com.dr.driver.service.service.DriverLevelConfigService;
import com.dr.driver.service.service.DriverQualityCoefficientConfigService;
import com.dr.driver.service.service.DriverRwbDailyService;
import com.dr.driver.service.service.DriverRwbCalcRuleConfigService;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.DriverQualityScoreSummaryService;
import com.dr.driver.service.service.OrderService;
import com.dr.driver.service.service.VehicleChargeService;
import com.dr.driver.service.service.AchievementProgressService;
import com.dr.driver.service.service.DriverCumulativeDataService;
import com.dr.driver.service.service.DriverMonthlyStatsService;
import com.dr.driver.service.service.DriverVehicleOrderEventDetailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

import org.redisson.api.RLock;

/**
 * 司机每日RWB产出服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverRwbDailyServiceImpl extends ServiceImpl<DriverRwbDailyMapper, DriverRwbDaily> implements DriverRwbDailyService {

    private final DriverRwbDailyMapper driverRwbDailyMapper;
    private final DriverUserService driverUserService;
    private final DriverRwbCalcRuleConfigService rwbCalcRuleConfigService;
    private final DriverLevelConfigService levelConfigService;
    private final OrderService orderService;
    private final RedissonLuaDistributedLockUtil redissonLockUtil;
    private final DriverQualityScoreSummaryService qualityScoreSummaryService;
    private final VehicleChargeService vehicleChargeService;
    private final VehicleChargeMapper vehicleChargeMapper;
    private final AchievementConfigService achievementConfigService;
    private final AchievementProgressMapper achievementProgressMapper;
    private final AchievementProgressService achievementProgressService;
    private final DriverCumulativeDataService driverCumulativeDataService;
    private final DriverMonthlyStatsService driverMonthlyStatsService;
    private final DriverVehicleOrderAlarmDetailMapper driverVehicleOrderAlarmDetailMapper;
    private final DriverVehicleOrderMapper driverVehicleOrderMapper;
    private final DriverQualityCoefficientConfigService qualityCoefficientConfigService;
    private final DriverVehicleOrderEventDetailService driverVehicleOrderEventDetailService;
    private final SysDictService sysDictService;

    // 默认配置值
    private static final BigDecimal DEFAULT_MILEAGE_RWB_RATE = new BigDecimal("0.30"); // 基础单位里程RWB
    private static final BigDecimal DEFAULT_POS_COMMISSION_RATE = new BigDecimal("0.02"); // 交易返佣比例 2%
    private static final int DEFAULT_BATTERY_SWAP_REWARD = 5; // 单次换电奖励RWB

    // 默认质素系数（从 driver_quality_coefficient_config 表获取）
    private static final BigDecimal DEFAULT_QUALITY_COEFFICIENT = new BigDecimal("1.00");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean calculateAndSaveDailyRwb(Long driverId, LocalDate calculateDate) {
        try {
            // 获取分布式锁
            String lockKey = "rwb:daily:" + driverId + ":" + calculateDate;
            RLock lock = null;
            try {
                lock = redissonLockUtil.tryLock(lockKey, 5, 30, TimeUnit.SECONDS);
                if (lock == null) {
                    log.warn("获取RWB每日计算锁失败，driverId: {}, date: {}", driverId, calculateDate);
                    return false;
                }

                // 1. 获取司机信息
                DriverUser driver = driverUserService.getById(driverId);
                if (driver == null) {
                    log.warn("司机 {} 不存在，跳过", driverId);
                    return false;
                }

                // 2. 查询是否已存在当日记录
                DriverRwbDaily existingRecord = driverRwbDailyMapper.findByDriverIdAndDate(driverId, calculateDate);

                // 3. 获取计算规则配置（从等级配置表获取里程基础系数，按等级区分）
                DriverLevelConfig levelConfig = levelConfigService.getByLevel(driver.getLevel());
                BigDecimal mileageRwbRateFromLevel = levelConfig != null ? levelConfig.getMileageRwbRate() : null;

                // 从全局规则配置获取其他参数
                DriverRwbCalcRuleConfig ruleConfig = getActiveRuleConfig();
                BigDecimal mileageRwbRate = mileageRwbRateFromLevel != null ? mileageRwbRateFromLevel
                        : (ruleConfig != null && ruleConfig.getMileageRwbRate() != null
                        ? ruleConfig.getMileageRwbRate() : DEFAULT_MILEAGE_RWB_RATE);
                BigDecimal posCommissionRate = ruleConfig != null && ruleConfig.getPosCommissionRate() != null
                        ? ruleConfig.getPosCommissionRate() : DEFAULT_POS_COMMISSION_RATE;
                Integer batterySwapReward = ruleConfig != null && ruleConfig.getBatterySwapReward() != null
                        ? ruleConfig.getBatterySwapReward() : DEFAULT_BATTERY_SWAP_REWARD;

                // 4. 获取等级配置中的等级倍率
                BigDecimal levelMultiplier = levelConfig != null && levelConfig.getLevelMultiplier() != null
                        ? levelConfig.getLevelMultiplier()
                        : getLevelMultiplier(driver.getLevel());

                // 5. 获取质素系数（模拟：从车载设备获取综合评分）
                BigDecimal compositeScore = getCompositeScore(driverId, calculateDate);
                BigDecimal qualityCoefficient = getQualityCoefficient(compositeScore);

                // 6. 获取当日数据（从订单表等查询）
                Map<String, Object> mileageResult = getDailyMileageWithTimeRange(driverId, calculateDate);
                BigDecimal dailyMileage = mileageResult.get("mileage") != null ? (BigDecimal) mileageResult.get("mileage") : BigDecimal.ZERO;
                LocalDateTime calcStartTime = (LocalDateTime) mileageResult.get("calcStartTime");
                LocalDateTime calcEndTime = (LocalDateTime) mileageResult.get("calcEndTime");
                log.info("司机 {} 日期 {} 获取里程: {}, calcStartTime: {}, calcEndTime: {}",
                        driverId, calculateDate, dailyMileage, calcStartTime, calcEndTime);
                BigDecimal dailyPosAmount = getDailyPosAmount(driverId, calculateDate);
                Integer dailyPosCount = getDailyPosCount(driverId, calculateDate);
                Integer dailyOrderCount = getDailyOrderCount(driverId, calculateDate);
                Integer dailyBatterySwapCount = getDailyBatterySwapCount(driverId, calculateDate);

                // 计算连续安全驾驶里程（按天计算，非累计）
                BigDecimal continuousSafeMileage = calculateContinuousSafeMileage(driverId, calculateDate, dailyMileage);

                // 如果里程为0，则不参与RWB计算（所有RWB都为0）
                BigDecimal mileageMiningRwb = BigDecimal.ZERO;
                BigDecimal posMiningRwb = BigDecimal.ZERO;
                BigDecimal batterySwapRewardRwb = BigDecimal.ZERO;
                BigDecimal achievementRewardRwb = BigDecimal.ZERO;
                BigDecimal totalRwb = BigDecimal.ZERO;
                if (dailyMileage != null && dailyMileage.compareTo(BigDecimal.ZERO) > 0) {
                    // 里程挖矿 = 里程 × 单位里程RWB × 等级倍率 × 质素系数
                    mileageMiningRwb = calculateMileageMiningRwb(dailyMileage, mileageRwbRate, levelMultiplier, qualityCoefficient);

                    // POS交易挖矿 = POS交易额 × 返佣比例 × 等级倍率 × 质素系数
                    posMiningRwb = calculatePosMiningRwb(dailyPosAmount, posCommissionRate, levelMultiplier, qualityCoefficient);

                    // 换电奖励 = 换电次数 × 单次奖励
                    batterySwapRewardRwb = BigDecimal.valueOf(dailyBatterySwapCount * batterySwapReward);

                    // 成就奖励RWB
                    achievementRewardRwb = calculateAchievementRewardRwb(driverId, calculateDate);

                    // 当日总RWB = 里程挖矿 + POS挖矿 + 换电奖励 + 成就奖励
                    // 统一四舍五入取整，存到数据库也用取整后的值（保证差额计算准确）
                    totalRwb = mileageMiningRwb.add(posMiningRwb).add(batterySwapRewardRwb).add(achievementRewardRwb)
                            .setScale(0, RoundingMode.HALF_UP);
                }

                // 8. 保存或更新记录（使用取整后的totalRwb）
                DriverRwbDaily record;
                if (existingRecord != null) {
                    record = existingRecord;
                } else {
                    record = new DriverRwbDaily();
                    record.setDriverId(driverId);
                    record.setCalculateDate(calculateDate);
                    record.setCreateTime(LocalDateTime.now());
                }

                record.setMileage(dailyMileage);
                record.setPosAmount(dailyPosAmount);
                record.setPosCount(dailyPosCount);
                record.setOrderCount(dailyOrderCount);
                record.setBatterySwapCount(dailyBatterySwapCount);
                record.setLevelMultiplier(levelMultiplier);
                record.setQualityCoefficient(qualityCoefficient);
                record.setCompositeScore(compositeScore);
                record.setContinuousSafeMileage(continuousSafeMileage);
                record.setMileageMiningRwb(mileageMiningRwb);
                record.setPosMiningRwb(posMiningRwb);
                record.setBatterySwapRewardRwb(batterySwapRewardRwb);
                record.setAchievementRewardRwb(achievementRewardRwb);
                record.setTotalRwb(totalRwb);
                // 设置计算时间段
                record.setCalcStartTime(calcStartTime);
                record.setCalcEndTime(calcEndTime);
                record.setUpdateTime(LocalDateTime.now());

                if (existingRecord != null) {
                    driverRwbDailyMapper.updateById(record);
                } else {
                    driverRwbDailyMapper.insert(record);
                }

                // 累加司机累计里程 mileage_total
                if (dailyMileage.compareTo(BigDecimal.ZERO) > 0) {
                    accumulateMileageTotal(driverId, dailyMileage);
                }

                log.info("司机 {} 日期 {} 的RWB计算完成，里程: {}, POS: {}, 换电: {}, 总RWB: {}",
                        driverId, calculateDate, dailyMileage, dailyPosAmount, dailyBatterySwapCount, totalRwb);

                // 10. 成就进度现在由前端判断，后端只记录已领取状态，无需在此更新
                // updateAchievementProgress(driverId);

                return true;
            } finally {
                if (lock != null && lock.isHeldByCurrentThread()) {
                    redissonLockUtil.unlock(lock);
                }
            }
        } catch (Exception e) {
            log.error("计算司机 {} 日期 {} 的RWB失败: {}", driverId, calculateDate, e.getMessage(), e);
            return false;
        }
    }

    @Override
    public DriverRwbDaily getByDriverIdAndDate(Long driverId, LocalDate calculateDate) {
        return driverRwbDailyMapper.findByDriverIdAndDate(driverId, calculateDate);
    }

    @Override
    public List<DriverRwbDaily> getByDate(LocalDate calculateDate) {
        return driverRwbDailyMapper.findByDate(calculateDate);
    }

    @Override
    public Integer getRealTimeContinuousSafeMileage(Long driverId) {
        if (driverId == null) {
            return 0;
        }
        try {
            // 1. 获取最新计算日期
            LocalDate lastCalcDate = driverRwbDailyMapper.getMaxCalculateDateByDriverId(driverId);
            if (lastCalcDate == null) {
                // 如果没有计算记录，返回累计表数据
                DriverCumulativeData cumulativeData = driverCumulativeDataService.getByDriverId(driverId);
                return cumulativeData != null && cumulativeData.getContinuousSafeMileage() != null
                        ? cumulativeData.getContinuousSafeMileage() : 0;
            }

            // 2. 获取累计表中的历史值（上次计算时的值）
            DriverCumulativeData cumulativeData = driverCumulativeDataService.getByDriverId(driverId);
            BigDecimal previousContinuousSafeMileage = BigDecimal.ZERO;
            if (cumulativeData != null && cumulativeData.getContinuousSafeMileage() != null) {
                previousContinuousSafeMileage = new BigDecimal(cumulativeData.getContinuousSafeMileage());
            }

            // 3. 从上次计算日期+1到今天的每一天计算
            LocalDate startDate = lastCalcDate.plusDays(1);
            LocalDate today = LocalDate.now();

            if (startDate.isAfter(today)) {
                // 如果上次计算就是今天，直接返回累计值
                return previousContinuousSafeMileage.intValue();
            }

            // 3.1 批量查询所有天的里程
            LocalDateTime rangeStart = startDate.atStartOfDay();
            LocalDateTime rangeEnd = today.plusDays(1).atStartOfDay();
            List<Map<String, Object>> dailyMileageList = driverVehicleOrderMapper.selectDailyMileageByDriverIdAndDateRange(
                    driverId, rangeStart, rangeEnd);
            // 转换为Map方便查询
            Map<LocalDate, BigDecimal> mileageMap = new HashMap<>();
            for (Map<String, Object> item : dailyMileageList) {
                Object dateObj = item.get("date");
                Object mileageObj = item.get("mileage");
                if (dateObj != null && mileageObj != null) {
                    LocalDate date;
                    if (dateObj instanceof java.sql.Date) {
                        date = ((java.sql.Date) dateObj).toLocalDate();
                    } else if (dateObj instanceof LocalDate) {
                        date = (LocalDate) dateObj;
                    } else {
                        date = LocalDate.parse(dateObj.toString());
                    }
                    mileageMap.put(date, new BigDecimal(mileageObj.toString()));
                }
            }

            // 3.2 批量查询所有天的违规记录
            List<Map<String, Object>> dailyViolationList = driverVehicleOrderMapper.selectDailyViolationByDriverIdAndDateRange(
                    driverId, rangeStart, rangeEnd);
            // 转换为Set方便查询
            Set<LocalDate> violationDates = new HashSet<>();
            for (Map<String, Object> item : dailyViolationList) {
                Object dateObj = item.get("date");
                if (dateObj != null) {
                    LocalDate date;
                    if (dateObj instanceof java.sql.Date) {
                        date = ((java.sql.Date) dateObj).toLocalDate();
                    } else if (dateObj instanceof LocalDate) {
                        date = (LocalDate) dateObj;
                    } else {
                        date = LocalDate.parse(dateObj.toString());
                    }
                    violationDates.add(date);
                }
            }

            // 3.3 遍历计算
            BigDecimal currentContinuousSafeMileage = previousContinuousSafeMileage;
            for (LocalDate date = startDate; !date.isAfter(today); date = date.plusDays(1)) {
                // 判断是否有违规
                if (violationDates.contains(date)) {
                    // 有违规，重置为0
                    currentContinuousSafeMileage = BigDecimal.ZERO;
                } else {
                    // 无违规，累加当天里程
                    BigDecimal dailyMileage = mileageMap.get(date);
                    if (dailyMileage != null && dailyMileage.compareTo(BigDecimal.ZERO) > 0) {
                        currentContinuousSafeMileage = currentContinuousSafeMileage.add(dailyMileage);
                    }
                }
            }

            return currentContinuousSafeMileage.intValue();
        } catch (Exception e) {
            log.error("获取司机 {} 实时连续安全驾驶里程失败: {}", driverId, e.getMessage(), e);
            // 失败时返回累计表数据
            DriverCumulativeData cumulativeData = driverCumulativeDataService.getByDriverId(driverId);
            return cumulativeData != null && cumulativeData.getContinuousSafeMileage() != null
                    ? cumulativeData.getContinuousSafeMileage() : 0;
        }
    }

    /**
     * 获取当前生效的计算规则
     */
    private DriverRwbCalcRuleConfig getActiveRuleConfig() {
        try {
            return rwbCalcRuleConfigService.getActiveRule();
        } catch (Exception e) {
            log.warn("获取RWB计算规则失败，使用默认配置: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 获取等级倍率
     * Tier 1: 1.0, Tier 2: 1.1, Tier 3: 1.2, 以此类推
     */
    private BigDecimal getLevelMultiplier(Integer level) {
        if (level == null || level <= 0) {
            return BigDecimal.ONE;
        }
        // 每一级增加0.1的倍率
        return BigDecimal.ONE.add(BigDecimal.valueOf(level - 1).multiply(new BigDecimal("0.1")));
    }

    /**
     * 获取综合评分（从素质评分表获取）
     * 综合评分 = 总分（包含4项：安全驾驶 + 车厢环境 + 换电站使用 + 出勤活跃度）
     */
    private BigDecimal getCompositeScore(Long driverId, LocalDate calculateDate) {
        try {
            String dateStr = calculateDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            DriverQualityScoreSummary summary = qualityScoreSummaryService.getByDriverIdAndDate(driverId, dateStr);
            if (summary != null && summary.getTotalQualityScore() != null) {
                // 使用total_quality_score（包含4项总和）
                return summary.getTotalQualityScore();
            }
            // 如果没有评分数据，返回默认值
            return new BigDecimal("75");
        } catch (Exception e) {
            log.warn("获取司机 {} 日期 {} 的综合评分失败: {}", driverId, calculateDate, e.getMessage());
            return new BigDecimal("75");
        }
    }

    /**
     * 根据综合评分获取质素系数
     */
    private BigDecimal getQualityCoefficient(BigDecimal compositeScore) {
        if (compositeScore == null) {
            return DEFAULT_QUALITY_COEFFICIENT;
        }
        // 从配置表获取质素系数
        DriverQualityCoefficientConfig config = qualityCoefficientConfigService.getByScore(compositeScore);
        if (config != null && config.getCoefficient() != null) {
            return config.getCoefficient();
        }
        // 如果配置表没有数据，使用默认
        return DEFAULT_QUALITY_COEFFICIENT;
    }

    /**
     * 计算里程挖矿RWB
     * 里程挖矿 = 里程 × 单位里程RWB × 等级倍率 × 质素系数
     */
    private BigDecimal calculateMileageMiningRwb(BigDecimal mileage, BigDecimal mileageRwbRate,
                                          BigDecimal levelMultiplier, BigDecimal qualityCoefficient) {
        if (mileage == null || mileage.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal rwb = mileage.multiply(mileageRwbRate)
                .multiply(levelMultiplier)
                .multiply(qualityCoefficient);
        return rwb.setScale(0, RoundingMode.HALF_UP);
    }

    /**
     * 计算POS交易挖矿RWB
     * POS交易挖矿 = POS交易额 × 返佣比例 × 等级倍率 × 质素系数
     * 统一四舍五入取整
     */
    private BigDecimal calculatePosMiningRwb(BigDecimal posAmount, BigDecimal posCommissionRate,
                                       BigDecimal levelMultiplier, BigDecimal qualityCoefficient) {
        if (posAmount == null || posAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal rwb = posAmount.multiply(posCommissionRate)
                .multiply(levelMultiplier)
                .multiply(qualityCoefficient);
        return rwb.setScale(0, RoundingMode.HALF_UP);
    }

    /**
     * 获取司机当日行驶里程（从订单表查询）
     * 只统计 driving_mileage > 0 的订单
     * 同时获取计算时间段（从分割记录中）
     *
     * @return Map包含: mileage(里程), calcStartTime(开始时间), calcEndTime(结束时间)
     */
    private Map<String, Object> getDailyMileageWithTimeRange(Long driverId, LocalDate date) {
        Map<String, Object> result = new HashMap<>();
        result.put("mileage", BigDecimal.ZERO);
        result.put("calcStartTime", (LocalDateTime) null);
        result.put("calcEndTime", (LocalDateTime) null);

        try {
            LocalDateTime dayStart = date.atStartOfDay();
            LocalDateTime dayEnd = date.atTime(LocalTime.MAX);

            log.info("开始查询司机 {} 日期 {} 的里程，查询条件: driverId={}, splitDate={}", driverId, date, driverId, date);

            // 只查询driver_vehicle_order_event_detail表中的分割记录
            // 不再从driver_vehicle_order表查询（因为drivingMileage是累计值不是当天值）
            List<DriverVehicleOrderEventDetail> splits = driverVehicleOrderEventDetailService.lambdaQuery()
                    .eq(DriverVehicleOrderEventDetail::getDriverId, driverId)
                    .eq(DriverVehicleOrderEventDetail::getSplitDate, date)
                    .list();

            log.info("查询结果: splits.size={}", splits != null ? splits.size() : "null");

            BigDecimal totalMileage = BigDecimal.ZERO;
            LocalDateTime minStart = null;
            LocalDateTime maxEnd = null;

            if (splits != null && !splits.isEmpty()) {
                log.info("司机 {} 日期 {} 找到 {} 条分割记录", driverId, date, splits.size());
                for (DriverVehicleOrderEventDetail split : splits) {
                    if (split.getSplitMileage() != null && split.getSplitMileage().compareTo(BigDecimal.ZERO) > 0) {
                        totalMileage = totalMileage.add(split.getSplitMileage());

                        // 获取最小开始时间
                        LocalDateTime startTime = split.getStartTime();
                        if (startTime != null) {
                            if (minStart == null || startTime.isBefore(minStart)) {
                                minStart = startTime;
                            }
                        }

                        // 获取最大结束时间
                        LocalDateTime endTime = split.getEndTime();
                        if (endTime != null) {
                            if (maxEnd == null || endTime.isAfter(maxEnd)) {
                                maxEnd = endTime;
                            }
                        }
                    }
                }
            }

            result.put("mileage", totalMileage);
            result.put("calcStartTime", minStart);
            result.put("calcEndTime", maxEnd);
            log.info("司机 {} 日期 {} 汇总完成，里程: {}, minStart: {}, maxEnd: {}",
                    driverId, date, totalMileage, minStart, maxEnd);

        } catch (Exception e) {
            log.error("获取司机 {} 日期 {} 的里程和时间段失败: {}", driverId, date, e.getMessage(), e);
        }

        return result;
    }

    /**
     * 获取司机当日行驶里程（兼容旧方法）
     */
    private BigDecimal getDailyMileage(Long driverId, LocalDate date) {
        Map<String, Object> result = getDailyMileageWithTimeRange(driverId, date);
        Object mileage = result.get("mileage");
        return mileage != null ? (BigDecimal) mileage : BigDecimal.ZERO;
    }

    /**
     * 获取司机当日POS电子支付交易额（从订单表查询）
     */
    private BigDecimal getDailyPosAmount(Long driverId, LocalDate date) {
        try {
            LocalDateTime dayStart = date.atStartOfDay();
            LocalDateTime dayEnd = date.atTime(LocalTime.MAX);

            // 查询当日订单的POS总金额
            List<DriverVehicleOrder> orders = orderService.lambdaQuery()
                    .eq(DriverVehicleOrder::getDriverId, driverId)
                    .isNotNull(DriverVehicleOrder::getActualReturnTime)
                    .ge(DriverVehicleOrder::getActualReturnTime, dayStart)
                    .le(DriverVehicleOrder::getActualReturnTime, dayEnd)
                    .list();

            BigDecimal totalPosAmount = BigDecimal.ZERO;
            if (orders != null && !orders.isEmpty()) {
                for (DriverVehicleOrder order : orders) {
                    if (order.getPosMoneyTotal() != null) {
                        totalPosAmount = totalPosAmount.add(order.getPosMoneyTotal());
                    }
                }
            }
            return totalPosAmount;
        } catch (Exception e) {
            log.warn("司机 {} 日期 {} 的POS金额失败: {}", driverId, date, e.getMessage());
            return BigDecimal.ZERO;
        }
    }

    /**
     * 获取司机当日POS电子支付笔数（从订单表查询）
     */
    private Integer getDailyPosCount(Long driverId, LocalDate date) {
        try {
            LocalDateTime dayStart = date.atStartOfDay();
            LocalDateTime dayEnd = date.atTime(LocalTime.MAX);

            // 查询当日订单的POS笔数总和
            List<DriverVehicleOrder> orders = orderService.lambdaQuery()
                    .eq(DriverVehicleOrder::getDriverId, driverId)
                    .isNotNull(DriverVehicleOrder::getActualReturnTime)
                    .ge(DriverVehicleOrder::getActualReturnTime, dayStart)
                    .le(DriverVehicleOrder::getActualReturnTime, dayEnd)
                    .list();

            int totalPosCount = 0;
            if (orders != null && !orders.isEmpty()) {
                for (DriverVehicleOrder order : orders) {
                    if (order.getPosCount() != null) {
                        totalPosCount += order.getPosCount();
                    }
                }
            }
            return totalPosCount;
        } catch (Exception e) {
            log.warn("司机 {} 日期 {} 的POS笔数失败: {}", driverId, date, e.getMessage());
            return 0;
        }
    }

    /**
     * 获取司机当日出勤次数（按天去重）
     * 出勤条件：当天总里程 >= 200 公里才算一次出勤
     */
    private Integer getDailyOrderCount(Long driverId, LocalDate date) {
        try {
            Set<LocalDate> workDays = new HashSet<>();

            // 从字典表获取出勤门槛（默认200公里）
            BigDecimal MIN_MILEAGE = sysDictService.getDictValueBigDecimal(
                    SysDictCodeConstant.WORK_DAY_MILEAGE_THRESHOLD, new BigDecimal("200"));

            // 1. 查询当日有还车时间且里程 >= 门槛的订单
            LocalDateTime dayStart = date.atStartOfDay();
            LocalDateTime dayEnd = date.atTime(LocalTime.MAX);

            List<DriverVehicleOrder> orders = orderService.lambdaQuery()
                    .eq(DriverVehicleOrder::getDriverId, driverId)
                    .isNotNull(DriverVehicleOrder::getActualReturnTime)
                    .ge(DriverVehicleOrder::getActualReturnTime, dayStart)
                    .le(DriverVehicleOrder::getActualReturnTime, dayEnd)
                    .ge(DriverVehicleOrder::getDrivingMileage, MIN_MILEAGE)
                    .list();

            if (orders != null && !orders.isEmpty()) {
                for (DriverVehicleOrder order : orders) {
                    workDays.add(order.getActualReturnTime().toLocalDate());
                }
            }

            // 2. 查询driver_vehicle_order_event_detail表中的分割记录
            // 只要当天累计里程 >= 门槛就算出勤
            log.info("开始查询司机 {} 日期 {} 的出勤记录", driverId, date);
            List<DriverVehicleOrderEventDetail> workSplits = driverVehicleOrderEventDetailService.lambdaQuery()
                    .eq(DriverVehicleOrderEventDetail::getDriverId, driverId)
                    .eq(DriverVehicleOrderEventDetail::getSplitDate, date)
                    .list();
            log.info("出勤记录查询结果: size={}", workSplits != null ? workSplits.size() : "null");

            if (workSplits != null && !workSplits.isEmpty()) {
                // 汇总当天的所有里程
                BigDecimal totalMileage = BigDecimal.ZERO;
                for (DriverVehicleOrderEventDetail split : workSplits) {
                    if (split.getSplitMileage() != null) {
                        totalMileage = totalMileage.add(split.getSplitMileage());
                    }
                }
                // 只有总里程 >= 200 才算出勤
                if (totalMileage.compareTo(MIN_MILEAGE) >= 0) {
                    workDays.add(date);
                }
            }

            return workDays.size();
        } catch (Exception e) {
            log.warn("司机 {} 日期 {} 的出勤次数失败: {}", driverId, date, e.getMessage());
            return 0;
        }
    }

    /**
     * 获取司机当日换电次数（从充电记录表查询）
     */
    private Integer getDailyBatterySwapCount(Long driverId, LocalDate date) {
        try {
            LocalDateTime dayStart = date.atStartOfDay();
            LocalDateTime dayEnd = date.atTime(LocalTime.MAX);

            // 通过子查询关联订单表，获取换电记录次数(type=2)
            Integer count = vehicleChargeMapper.countByDriverIdAndTimeRangeAndType(driverId, dayStart, dayEnd, 2);

            return count != null ? count : 0;
        } catch (Exception e) {
            log.warn("司机 {} 日期 {} 的换电次数失败: {}", driverId, date, e.getMessage());
            return 0;
        }
    }


    /**
     * 计算连续安全驾驶里程（累加）
     * 从driver_rwb_daily表获取前一天的值，累加当天里程
     */
    private BigDecimal calculateContinuousSafeMileage(Long driverId, LocalDate date, BigDecimal dailyMileage) {
        try {
            // 1. 检查当天是否有违规记录
            LocalDateTime dayStart = date.atStartOfDay();
            LocalDateTime dayEnd = date.atTime(LocalTime.MAX);

            // 查询当天的报警记录（急煞、超速、急弯）
            Integer violationCount = driverVehicleOrderMapper.countViolationByDriverIdAndDateRange(
                    driverId, dayStart, dayEnd);

            BigDecimal currentContinuousSafeMileage;

            // 2. 判断是有违规按业务要求需要展示"连续"概念的里程，如果当天有违规则显示0，无违规显示当天里程
            if (violationCount > 0) {
                // 有违规，连续安全驾驶里程重置为0
                currentContinuousSafeMileage = BigDecimal.ZERO;
                log.info("司机 {} 日期 {} 有违规记录{}次，连续安全驾驶里程重置为0", driverId, date, violationCount);
            } else {
                // 无违规，显示当天里程
                currentContinuousSafeMileage = dailyMileage != null ? dailyMileage : BigDecimal.ZERO;
                log.info("司机 {} 日期 {} 无违规，连续安全驾驶里程: {}", driverId, date, currentContinuousSafeMileage);
            }

            return currentContinuousSafeMileage;
        } catch (Exception e) {
            log.error("计算司机 {} 连续安全驾驶里程失败: {},异常:{}", driverId, date, e.getMessage());
            return BigDecimal.ZERO;
        }
    }

    /**
     * 计算成就奖励RWB
     * 只统计已领取奖励(状态=2)且领取时间(claimTime)是当天的成就
     * 哪天领取就在哪天显示成就奖励
     */
    private BigDecimal calculateAchievementRewardRwb(Long driverId, LocalDate calculateDate) {
        try {
            // 获取司机所有成就进度
            List<AchievementProgress> progressList = achievementProgressMapper.getByUserId(driverId);
            log.info("司机 {} 成就进度数量: {}", driverId, progressList != null ? progressList.size() : 0);
            if (progressList == null || progressList.isEmpty()) {
                return BigDecimal.ZERO;
            }

            int totalReward = 0;
            for (AchievementProgress progress : progressList) {
                log.info("司机 {} 成就 {} 状态: {}, 领取时间: {}",
                        driverId, progress.getAchievementCode(), progress.getStatus(), progress.getClaimTime());

                // 只计算已领取奖励(状态=2)且领取时间是当天的成就
                if (progress.getStatus() != null && progress.getStatus() == 2) {
                    // 检查claimTime是否是当天
                    if (progress.getClaimTime() != null) {
                        LocalDate claimDate = progress.getClaimTime().toLocalDate();
                        if (claimDate.equals(calculateDate)) {
                            // 获取成就配置获取奖励金额
                            AchievementConfig config = achievementConfigService.getByCode(progress.getAchievementCode());
                            log.info("司机 {} 成就 {} 领取时间: {}, 配置: {}",
                                    driverId, progress.getAchievementCode(), claimDate, config);
                            if (config != null && config.getRwbReward() != null) {
                                totalReward += config.getRwbReward();
                                log.info("司机 {} 在 {} 领取成就 {}, 奖励 {} RWB",
                                        driverId, calculateDate, progress.getAchievementCode(), config.getRwbReward());
                            }
                        }
                    }
                }
            }

            log.info("司机 {} 日期 {} 成就奖励RWB: {}", driverId, calculateDate, totalReward);
            return BigDecimal.valueOf(totalReward);
        } catch (Exception e) {
            log.error("计算司机 {} 成就奖励失败: {}", driverId, e.getMessage(), e);
            return BigDecimal.ZERO;
        }
    }

    /**
     * 同步RWB到司机钱包
     * 如果记录已存在，计算差额；如果是新记录，添加全部
     */
    private void syncRwbToWallet(Long driverId, BigDecimal newTotalRwb, BigDecimal oldTotalRwb) {
        try {
            // 计算差额：如果有旧值，取差额；否则取全部
            BigDecimal addAmount;
            if (oldTotalRwb != null && oldTotalRwb.compareTo(BigDecimal.ZERO) > 0) {
                addAmount = newTotalRwb.subtract(oldTotalRwb);
                log.info("司机 {} 更新RWB计算，差额: {} - {} = {}", driverId, newTotalRwb, oldTotalRwb, addAmount);
            } else {
                addAmount = newTotalRwb;
                log.info("司机 {} 新增RWB计算，添加: {}", driverId, addAmount);
            }

            // 如果没有新增额度，直接返回
            if (addAmount == null || addAmount.compareTo(BigDecimal.ZERO) <= 0) {
                log.info("司机 {} 无新增RWB，跳过钱包同步", driverId);
                return;
            }

            DriverUser driver = driverUserService.getById(driverId);
            if (driver != null) {
                BigDecimal currentBalance = driver.getRwbBalance();
                if (currentBalance == null) {
                    currentBalance = BigDecimal.ZERO;
                }
                // 四舍五入取整
                BigDecimal roundedRwb = addAmount.setScale(0, RoundingMode.HALF_UP);
                BigDecimal newBalance = currentBalance.add(roundedRwb);

                // 更新用户RWB余额
                com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<DriverUser> updateWrapper =
                        new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<>();
                updateWrapper.eq(DriverUser::getId, driverId)
                        .set(DriverUser::getRwbBalance, newBalance);
                driverUserService.update(updateWrapper);

                log.info("司机 {} 钱包已添加 {} RWB（取整后），当前余额: {}", driverId, roundedRwb, newBalance);
            }
        } catch (Exception e) {
            log.error("同步RWB到司机 {} 钱包失败: {}", driverId, e.getMessage(), e);
        }
    }

    /**
     * 更新成就进度
     * 根据累计数据和月度统计更新所有成就的进度，并标记完成的成就
     */
    private void updateAchievementProgress(Long driverId) {
        try {
            // 获取司机累计数据
            DriverCumulativeData cumulativeData = driverCumulativeDataService.getByDriverId(driverId);
            if (cumulativeData == null) {
                log.warn("司机 {} 无累计数据，跳过成就进度更新", driverId);
                return;
            }

            // 获取上个月度统计（用于数码类成就）
            String lastMonth = LocalDate.now().minusMonths(1).format(java.time.format.DateTimeFormatter.ofPattern("yyyyMM"));
            DriverMonthlyStats monthlyStats = driverMonthlyStatsService.getByDriverIdAndMonth(driverId, lastMonth);

            // 获取所有成就配置
            List<AchievementConfig> configs = achievementConfigService.getAllActiveAchievements();

            for (AchievementConfig config : configs) {
                Integer currentValue = getCurrentValueByAchievement(config, cumulativeData, monthlyStats);
                if (currentValue == null) {
                    continue;
                }

                // 获取或创建成就进度
                AchievementProgress progress = achievementProgressService.getByDriverIdAndCode(driverId, config.getAchievementCode());
                if (progress == null) {
                    // 创建新进度
                    progress = new AchievementProgress();
                    progress.setDriverId(driverId);
                    progress.setAchievementCode(config.getAchievementCode());
                    progress.setCurrentValue(currentValue);
                    progress.setStatus(0); // 进行中
                    progress.setCreateTime(LocalDateTime.now());
                    progress.setUpdateTime(LocalDateTime.now());
                    achievementProgressService.save(progress);
                    log.info("创建成就进度: driverId={}, code={}, value={}", driverId, config.getAchievementCode(), currentValue);
                } else if (progress.getStatus() != 2) {
                    // 已领取奖励的成就不再更新
                    progress.setCurrentValue(currentValue);
                    progress.setUpdateTime(LocalDateTime.now());

                    // 检查是否完成
                    if (config.getTargetValue() != null && currentValue >= config.getTargetValue()) {
                        progress.setStatus(1); // 已完成
                        log.info("成就已完成: driverId={}, code={}, value={}, target={}",
                                driverId, config.getAchievementCode(), currentValue, config.getTargetValue());
                    }

                    achievementProgressService.updateById(progress);
                    log.info("更新成就进度: driverId={}, code={}, value={}", driverId, config.getAchievementCode(), currentValue);
                }
            }
        } catch (Exception e) {
            log.error("更新司机 {} 成就进度失败: {}", driverId, e.getMessage(), e);
        }
    }

    /**
     * 根据成就配置获取当前值
     */
    private Integer getCurrentValueByAchievement(AchievementConfig config, DriverCumulativeData cumulativeData, DriverMonthlyStats monthlyStats) {
        if (cumulativeData == null) {
            return 0;
        }

        switch (config.getCategory()) {
            case 1: // 换电类 - 累计换电次数
                return cumulativeData.getTotalPowerSwapCount() != null ? cumulativeData.getTotalPowerSwapCount() : 0;
            case 2: // 换电忠诚 - 连续工作天数
                return cumulativeData.getConsecutiveWorkDays() != null ? cumulativeData.getConsecutiveWorkDays() : 0;
            case 3: // 里程类 - 累计里程
                return cumulativeData.getTotalMileage() != null ? cumulativeData.getTotalMileage().intValue() : 0;
            case 4: // 数码类 - 月度POS占比
                if (monthlyStats != null && monthlyStats.getMonthlyMileage() != null
                        && monthlyStats.getMonthlyMileage().compareTo(BigDecimal.ZERO) > 0
                        && monthlyStats.getMonthlyPosAmount() != null) {
                    BigDecimal ratio = monthlyStats.getMonthlyPosAmount()
                            .divide(monthlyStats.getMonthlyMileage(), 2, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100));
                    return ratio.intValue();
                }
                return 0;
            default:
                return 0;
        }
    }

    /**
     * 累加司机累计里程
     */
    private void accumulateMileageTotal(Long driverId, BigDecimal mileage) {
        try {
            DriverUser driver = driverUserService.getById(driverId);
            if (driver != null) {
                BigDecimal currentMileage = driver.getMileageTotal() != null ? driver.getMileageTotal() : BigDecimal.ZERO;
                BigDecimal newMileage = currentMileage.add(mileage);
                DriverUser updateDriver = new DriverUser();
                updateDriver.setId(driverId);
                updateDriver.setMileageTotal(newMileage);
                driverUserService.updateById(updateDriver);
                log.info("司机 {} 累计里程累加成功，里程: {}，累计: {}", driverId, mileage, newMileage);
            }
        } catch (Exception e) {
            log.error("司机 {} 累计里程累加失败: {}", driverId, e.getMessage(), e);
        }
    }
}
