package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.common.common.dto.response.app.DriverMonthlyStatsResponse;
import com.dr.driver.common.common.dto.response.app.DriverTodayStatsResponse;
import com.dr.driver.common.common.util.RedissonLuaDistributedLockUtil;
import com.dr.driver.common.common.constant.RedissonDistributedConstant;
import com.dr.driver.common.common.constant.RedisKeyConstant;
import com.dr.driver.common.common.enums.RwbTransactionTypeEnum;
import com.dr.driver.service.entity.DriverRwbDaily;
import com.dr.driver.service.entity.DriverRwbSummary;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.entity.VehicleCharge;
import com.dr.driver.service.entity.AchievementProgress;
import com.dr.driver.service.entity.AchievementConfig;
import com.dr.driver.service.mapper.DriverRwbSummaryMapper;

import java.util.Map;
import com.dr.driver.service.mapper.DriverUserMapper;
import com.dr.driver.service.mapper.VehicleChargeMapper;
import com.dr.driver.service.service.DriverRwbDailyService;
import com.dr.driver.service.service.DriverRwbSummaryService;
import com.dr.driver.service.service.DriverRwbTransactionLogService;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.AchievementProgressService;
import com.dr.driver.service.service.AchievementConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.redisson.api.RLock;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * RWB综合表服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverRwbSummaryServiceImpl extends ServiceImpl<DriverRwbSummaryMapper, DriverRwbSummary> implements DriverRwbSummaryService {

    private final DriverRwbSummaryMapper driverRwbSummaryMapper;
    private final DriverUserService driverUserService;
    private final DriverUserMapper driverUserMapper;
    private final DriverRwbDailyService rwbDailyService;
    private final RedissonLuaDistributedLockUtil redissonLockUtil;
    private final VehicleChargeMapper vehicleChargeMapper;
    private final AchievementProgressService achievementProgressService;
    private final AchievementConfigService achievementConfigService;
    private final DriverRwbTransactionLogService driverRwbTransactionLogService;

    @Override
    public DriverRwbSummary getByDriverIdAndDate(Long driverId, String calculateDate) {
        return driverRwbSummaryMapper.selectByDriverIdAndDate(driverId, calculateDate);
    }

    /**
     * 计算当天领取的成就奖励总额
     * 只统计claimTime是当天的成就
     */
    private int calculateClaimedAchievementReward(Long driverId, String calculateDate) {
        try {
            // 解析计算日期
            LocalDate date = LocalDate.parse(calculateDate);

            // 获取所有已领取的成就进度
            List<AchievementProgress> claimedProgressList = achievementProgressService.lambdaQuery()
                    .eq(AchievementProgress::getDriverId, driverId)
                    .eq(AchievementProgress::getStatus, 2) // 2-已领取
                    .list();

            if (claimedProgressList == null || claimedProgressList.isEmpty()) {
                return 0;
            }

            // 计算当天领取的成就奖励总额
            int totalReward = 0;
            for (AchievementProgress progress : claimedProgressList) {
                // 检查claimTime是否是当天
                if (progress.getClaimTime() != null) {
                    LocalDate claimDate = progress.getClaimTime().toLocalDate();
                    if (claimDate.equals(date)) {
                        AchievementConfig config = achievementConfigService.getByCode(progress.getAchievementCode());
                        if (config != null && config.getRwbReward() != null) {
                            totalReward += config.getRwbReward();
                            log.info("司机 {} 在 {} 领取成就 {}, 奖励 {} RWB",
                                    driverId, calculateDate, progress.getAchievementCode(), config.getRwbReward());
                        }
                    }
                }
            }

            log.info("司机 {} 日期 {} 当天领取成就奖励总额: {}", driverId, calculateDate, totalReward);
            return totalReward;
        } catch (Exception e) {
            log.error("计算当天领取成就奖励失败: driverId={}, calculateDate={}, error={}", driverId, calculateDate, e.getMessage());
            return 0;
        }
    }

    @Override
    public List<DriverRwbSummary> listByDriverId(Long driverId) {
        QueryWrapper<DriverRwbSummary> wrapper = new QueryWrapper<>();
        wrapper.eq("driver_id", driverId);
        wrapper.orderByDesc("calculate_date");
        return driverRwbSummaryMapper.selectList(wrapper);
    }

    @Override
    public IPage<DriverRwbSummary> pageByDate(Page<DriverRwbSummary> page, String startDate, String endDate, String driverName) {
        QueryWrapper<DriverRwbSummary> wrapper = new QueryWrapper<>();
        if (startDate != null && !startDate.isEmpty()) {
            wrapper.ge("calculate_date", startDate);
        }
        if (endDate != null && !endDate.isEmpty()) {
            wrapper.le("calculate_date", endDate);
        }
        if (driverName != null && !driverName.isEmpty()) {
            wrapper.like("driver_name", driverName);
        }
        // 公里数必须大于0
        wrapper.gt("mileage", 0);
        wrapper.orderByDesc("calculate_date");
        return driverRwbSummaryMapper.selectPage(page, wrapper);
    }

    @Override
    public IPage<Map<String, Object>> pageByDateWithQualityScore(Page<DriverRwbSummary> page, String startDate, String endDate, String driverName, List<String> excludeUsernames) {
        int offset = (int) ((page.getCurrent() - 1) * page.getSize());
        int limit = (int) page.getSize();

        List<Map<String, Object>> list = driverRwbSummaryMapper.selectPageList(startDate, endDate, driverName, excludeUsernames, offset, limit);
        long total = driverRwbSummaryMapper.selectCount(startDate, endDate, driverName, excludeUsernames);

        Page<Map<String, Object>> result = new Page<>(page.getCurrent(), page.getSize(), total);
        result.setRecords(list);
        return result;
    }

    @Override
    public IPage<DriverRwbSummary> pageByDateEntity(Page<DriverRwbSummary> page, String startDate, String endDate, String driverName, List<String> excludeUsernames) {
        int offset = (int) ((page.getCurrent() - 1) * page.getSize());
        int limit = (int) page.getSize();

        List<DriverRwbSummary> list = driverRwbSummaryMapper.selectPageListEntity(startDate, endDate, driverName, excludeUsernames, offset, limit);
        long total = driverRwbSummaryMapper.selectCount(startDate, endDate, driverName, excludeUsernames);

        Page<DriverRwbSummary> result = new Page<>(page.getCurrent(), page.getSize(), total);
        result.setRecords(list);
        return result;
    }

    @Override
    public List<DriverRwbSummary> listByDate(String startDate, String endDate, String driverName) {
        QueryWrapper<DriverRwbSummary> wrapper = new QueryWrapper<>();
        if (startDate != null && !startDate.isEmpty()) {
            wrapper.ge("calculate_date", startDate);
        }
        if (endDate != null && !endDate.isEmpty()) {
            wrapper.le("calculate_date", endDate);
        }
        if (driverName != null && !driverName.isEmpty()) {
            wrapper.like("driver_name", driverName);
        }
        // 公里数必须大于0
        wrapper.gt("mileage", 0);
        wrapper.orderByDesc("calculate_date");
        return driverRwbSummaryMapper.selectList(wrapper);
    }

    @Override
    public List<DriverRwbSummary> listByDate(String calculateDate, String driverName) {
        QueryWrapper<DriverRwbSummary> wrapper = new QueryWrapper<>();
        if (calculateDate != null && !calculateDate.isEmpty()) {
            wrapper.eq("calculate_date", calculateDate);
        }
        if (driverName != null && !driverName.isEmpty()) {
            wrapper.like("driver_name", driverName);
        }
        wrapper.gt("mileage", 0);
        wrapper.orderByDesc("calculate_date");
        return driverRwbSummaryMapper.selectList(wrapper);
    }

    @Override
    public List<Map<String, Object>> listByDateForExport(String startDate, String endDate, String driverName, List<String> excludeUsernames) {
        log.info("RWB导出查询参数: startDate={}, endDate={}, driverName={}, excludeUsernames={}", startDate, endDate, driverName, excludeUsernames);
        List<Map<String, Object>> list = driverRwbSummaryMapper.selectListForExport(startDate, endDate, driverName, excludeUsernames);
        log.info("RWB导出查询结果数量: {}", list != null ? list.size() : 0);
        if (list != null && !list.isEmpty()) {
            log.info("RWB导出第一条数据: {}", list.get(0));
        }
        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean calculateAndUpdateDailySummary(Long driverId, String calculateDate) {
        // 入口处加分布式锁，按司机+日期加锁，防止同一司机重复结算
        String lockKey = String.format(RedissonDistributedConstant.RWB_SETTLEMENT_LOCK_KEY, driverId, calculateDate);
        log.info("【结算锁】尝试获取锁: key={}", lockKey);
        RLock lock = redissonLockUtil.tryLockWithRetry(lockKey);
        if (lock == null) {
            log.error("【结算锁】获取锁失败，跳过执行: driverId={}, date={}", driverId, calculateDate);
            return false;
        }
        log.info("【结算锁】获取锁成功: key={}", lockKey);

        try {
            // 1. 获取司机信息
            DriverUser driver = driverUserService.getById(driverId);
            if (driver == null) {
                log.warn("司机 {} 不存在，跳过", driverId);
                return false;
            }

            // 2. 查询是否已存在当日汇总记录
            DriverRwbSummary existingSummary = getByDriverIdAndDate(driverId, calculateDate);

            // 3. 查询driver_rwb_daily表获取当日数据
            DriverRwbDaily dailyRwb = rwbDailyService.getByDriverIdAndDate(driverId, LocalDate.parse(calculateDate));
            log.info("司机 {} 日期 {} 获取dailyRwb: calcStartTime={}, calcEndTime={}, mileage={}",
                    driverId, calculateDate, dailyRwb.getCalcStartTime(), dailyRwb.getCalcEndTime(), dailyRwb.getMileage());

            if (dailyRwb == null) {
                log.warn("司机 {} 在 {} 没有RWB产出记录，跳过", driverId, calculateDate);
                return false;
            }

            // 4. 获取昨日数据用于计算趋势
            LocalDate yesterday = LocalDate.parse(calculateDate).minusDays(1);
            String yesterdayStr = yesterday.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            DriverRwbSummary yesterdaySummary = getByDriverIdAndDate(driverId, yesterdayStr);
            BigDecimal yesterdayRwb = yesterdaySummary != null ? yesterdaySummary.getTotalIncomeRwb() : null;

            // 5. 构建或更新汇总记录
            DriverRwbSummary summary;
            if (existingSummary != null) {
                summary = existingSummary;
            } else {
                summary = new DriverRwbSummary();
                summary.setDriverId(driverId);
                summary.setCalculateDate(calculateDate);
            }

            // 设置司机信息
            String username = driver.getUsername();
            String driverPhone = driver.getPhone();
            summary.setDriverName(username);
            summary.setDriverPhone(driverPhone != null ? driverPhone : "");

            // 从driver_rwb_daily获取数据
            summary.setMileageMiningRwb(dailyRwb.getMileageMiningRwb() != null ? dailyRwb.getMileageMiningRwb().intValue() : 0);
            summary.setPosMiningRwb(dailyRwb.getPosMiningRwb() != null ? dailyRwb.getPosMiningRwb().intValue() : 0);
            summary.setBatterySwapRewardRwb(dailyRwb.getBatterySwapRewardRwb() != null ? dailyRwb.getBatterySwapRewardRwb().intValue() : 0);
            summary.setAchievementRewardRwb(dailyRwb.getAchievementRewardRwb() != null ? dailyRwb.getAchievementRewardRwb().intValue() : 0);
            summary.setContinuousWorkBonusRwb(0);
            // 四舍五入取整后再保存，确保数据一致性
            BigDecimal roundedTotalRwb = dailyRwb.getTotalRwb() != null
                    ? dailyRwb.getTotalRwb().setScale(0, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            summary.setTotalOutputRwb(roundedTotalRwb);
            summary.setTotalIncomeRwb(roundedTotalRwb);
            summary.setLevelMultiplier(dailyRwb.getLevelMultiplier());
            summary.setQualityCoefficient(dailyRwb.getQualityCoefficient());
            summary.setLastDayRwb(yesterdayRwb != null ? yesterdayRwb : BigDecimal.ZERO);

            // 设置行驶里程、出勤次数、POS交易金额和笔数
            summary.setMileage(dailyRwb.getMileage() != null ? dailyRwb.getMileage() : BigDecimal.ZERO);
            summary.setWorkCount(dailyRwb.getOrderCount() != null ? dailyRwb.getOrderCount() : 0);
            summary.setPosAmount(dailyRwb.getPosAmount() != null ? dailyRwb.getPosAmount() : BigDecimal.ZERO);
            summary.setPosCount(dailyRwb.getPosCount() != null ? dailyRwb.getPosCount() : 0);
            summary.setContinuousSafeMileage(dailyRwb.getContinuousSafeMileage() != null ? dailyRwb.getContinuousSafeMileage() : BigDecimal.ZERO);
            // 设置计算时间段
            summary.setCalcStartTime(dailyRwb.getCalcStartTime());
            summary.setCalcEndTime(dailyRwb.getCalcEndTime());

            // 9. 查询充电/换电统计
            LocalDate chargeDate = LocalDate.parse(calculateDate);
            LocalDateTime dayStart = chargeDate.atStartOfDay();
            LocalDateTime dayEnd = chargeDate.atTime(java.time.LocalTime.MAX);

            // 充电次数和金额 (type=1)
            Integer chargeCount = vehicleChargeMapper.countByDriverIdAndTimeRangeAndType(driverId, dayStart, dayEnd, 1);
            BigDecimal chargeAmount = vehicleChargeMapper.sumFeeByDriverIdAndTimeRangeAndType(driverId, dayStart, dayEnd, 1);
            summary.setChargeCount(chargeCount != null ? chargeCount : 0);
            summary.setChargeAmount(chargeAmount != null ? chargeAmount : BigDecimal.ZERO);

            // 换电次数和金额 (type=2)
            Integer swapCount = vehicleChargeMapper.countByDriverIdAndTimeRangeAndType(driverId, dayStart, dayEnd, 2);
            BigDecimal swapAmount = vehicleChargeMapper.sumFeeByDriverIdAndTimeRangeAndType(driverId, dayStart, dayEnd, 2);
            summary.setSwapCount(swapCount != null ? swapCount : 0);
            summary.setSwapAmount(swapAmount != null ? swapAmount : BigDecimal.ZERO);

            // 保存或更新 - 使用原子操作避免Deadlock
            summary.setCreateTime(LocalDateTime.now());
            summary.setUpdateTime(LocalDateTime.now());

            // 10. 如果记录不存在，先尝试原子插入占位记录（防止并发重复插入）
            // 重新查询最新的记录状态
            DriverRwbSummary latestSummary = getByDriverIdAndDate(driverId, calculateDate);

            if (latestSummary == null) {
                // 记录不存在，尝试原子插入占位记录
                summary.setSyncedRwbBalance(BigDecimal.ZERO);  // 先设置0表示待同步
                int inserted = driverRwbSummaryMapper.atomicInsertIfNotExists(summary);
                if (inserted == 0) {
                    // 插入失败，说明记录已被其他线程插入，重新查询
                    latestSummary = getByDriverIdAndDate(driverId, calculateDate);
                    log.info("司机 {} 日期 {} 插入占位记录失败，记录已存在", driverId, calculateDate);
                } else {
                    log.info("司机 {} 日期 {} 插入占位记录成功，synced_rwb_balance=0", driverId, calculateDate);
                }
            }

            // 重新获取最新记录状态
            latestSummary = getByDriverIdAndDate(driverId, calculateDate);
            if (latestSummary == null) {
                log.error("司机 {} 日期 {} 查询记录失败", driverId, calculateDate);
                return false;
            }

            // 11. 记录已存在，检查是否已有同步金额（>0表示已发放过，跳过）
            // 注意：synced_rwb_balance=0 是占位记录，需要继续处理
            if (latestSummary.getSyncedRwbBalance() != null && latestSummary.getSyncedRwbBalance().compareTo(BigDecimal.ZERO) > 0) {
                log.info("司机 {} 日期 {} 已存在synced_rwb_balance={}，跳过", driverId, calculateDate, latestSummary.getSyncedRwbBalance());
                // 即使跳过，也需要更新calc_start_time和calc_end_time字段
                if (latestSummary.getCalcStartTime() == null || latestSummary.getCalcEndTime() == null) {
                    latestSummary.setCalcStartTime(dailyRwb.getCalcStartTime());
                    latestSummary.setCalcEndTime(dailyRwb.getCalcEndTime());
                    latestSummary.setUpdateTime(LocalDateTime.now());
                    driverRwbSummaryMapper.updateById(latestSummary);
                    log.info("司机 {} 日期 {} 更新calc_start_time和calc_end_time完成", driverId, calculateDate);
                }
                return true;
            }

            // 只有应发金额>0才继续发放
            if (roundedTotalRwb.compareTo(BigDecimal.ZERO) > 0) {

                // 先尝试原子占坑
                int claimed = driverRwbSummaryMapper.claimSettlement(driverId, calculateDate, roundedTotalRwb);
                if (claimed == 0) {
                    log.info("司机 {} 日期 {} 占坑失败，已被其他线程抢先，跳过发放", driverId, calculateDate);
                    return true;
                }
                log.info("司机 {} 日期 {} 占坑成功，开始发放RWB", driverId, calculateDate);

                // 保存summary
                summary.setSyncedRwbBalance(roundedTotalRwb);
                int affected = driverRwbSummaryMapper.atomicSaveOrUpdate(summary);
                log.info("司机 {} 日期 {} RWB汇总保存完成，affectedRows={}", driverId, calculateDate, affected);

                // 发放RWB
                log.info("司机 {} 日期 {} 开始发放RWB，roundedTotalRwb={}", driverId, calculateDate, roundedTotalRwb);
                // 直接发放全额，不需要检查existingSynced
                boolean distributeResult = driverUserService.additionRwbToUserBalance(driverId, roundedTotalRwb, RwbTransactionTypeEnum.DAILY_OUTPUT.getCode(), calculateDate, RwbTransactionTypeEnum.DAILY_OUTPUT.getMessage());

                // 发放完成后，单独更新syncedRwbBalance
                if (distributeResult) {
                    // 同步成功，更新syncedRwbBalance为实际发放金额
                    DriverRwbSummary updateSummary = getByDriverIdAndDate(driverId, calculateDate);
                    if (updateSummary != null) {
                        updateSummary.setSyncedRwbBalance(roundedTotalRwb);
                        updateSummary.setUpdateTime(LocalDateTime.now());
                        driverRwbSummaryMapper.updateById(updateSummary);
                        log.info("司机 {} 日期 {} syncedRwbBalance更新为{}", driverId, calculateDate, roundedTotalRwb);
                    }
                } else {
                    // 发放失败，记录失败状态
                    log.warn("司机 {} 日期 {} RWB发放到余额失败", driverId, calculateDate);
                }
            }

            log.info("司机 {} 的日RWB摘要计算完成，日期：{}，总收益RWB：{}", driverId, calculateDate, roundedTotalRwb);
            return true;
        } catch (Exception e) {
            log.error("计算日RWB摘要失败: {}", e.getMessage(), e);
            throw new RuntimeException("计算日RWB摘要失败: " + e.getMessage(), e);
        } finally {
            // 释放结算锁
            redissonLockUtil.unlock(lock);
        }
    }

    /**
     * 根据日期计算司机排名
     */
    private Integer calculateRankByDate(String calculateDate, Integer totalIncomeRwb) {
        QueryWrapper<DriverRwbSummary> wrapper = new QueryWrapper<>();
        wrapper.eq("calculate_date", calculateDate);
        wrapper.orderByDesc("total_income_rwb");
        List<DriverRwbSummary> summaries = driverRwbSummaryMapper.selectList(wrapper);

        BigDecimal targetRwb = totalIncomeRwb != null ? BigDecimal.valueOf(totalIncomeRwb) : BigDecimal.ZERO;
        for (int i = 0; i < summaries.size(); i++) {
            if (summaries.get(i).getTotalIncomeRwb() != null && summaries.get(i).getTotalIncomeRwb().compareTo(targetRwb) == 0) {
                return i + 1;
            }
        }
        return summaries.size() + 1;
    }

    
    /**
     * 计算趋势
     */
    private String calculateTrend(BigDecimal lastRwb, BigDecimal currentRwb) {
        if (lastRwb == null) {
            return null;
        }
        if (currentRwb == null) {
            return null;
        }
        if (currentRwb.compareTo(lastRwb) > 0) {
            return "上升";
        } else if (currentRwb.compareTo(lastRwb) < 0) {
            return "下降";
        } else {
            return "持平";
        }
    }

    /**
     * 发放RWB到用户余额
     * @param driverId 司机ID
     * @return 是否成功
     */
    @Override
    public List<DriverMonthlyStatsResponse> twoMonthlyStats(Long driverId) {
        return driverRwbSummaryMapper.twoMonthlyStats(driverId);
    }

    @Override
    public List<DriverTodayStatsResponse> toDayStatsList(Long userId) {
        return driverRwbSummaryMapper.toDayStats(userId);
    }

    @Override
    public void saveRwbOutput(Long driverId, String calculateDate, Integer rwbAmount, RwbOutputTypeEnum type) {
        if (driverId == null || calculateDate == null || rwbAmount == null || rwbAmount <= 0) {
            return;
        }

        // 加分布式锁，防止并发
        String lockKey = String.format(RedisKeyConstant.RWB_OUTPUT_LOCK_KEY, driverId, calculateDate);
        RLock lock = null;
        try {
            lock = redissonLockUtil.tryLockWithRetry(lockKey);
            if (lock == null) {
                log.warn("获取RWB产出锁失败: driverId={}, date={}", driverId, calculateDate);
                return;
            }

            BigDecimal rwb = BigDecimal.valueOf(rwbAmount);

            // 查询或创建记录
            DriverRwbSummary summary = getByDriverIdAndDate(driverId, calculateDate);
            boolean isNew = false;
            if (summary == null) {
                summary = new DriverRwbSummary();
                summary.setDriverId(driverId);
                summary.setCalculateDate(calculateDate);
                isNew = true;
            }

            // 根据类型设置对应字段
            switch (type) {
                case MILEAGE:
                    summary.setMileageMiningRwb(rwbAmount);
                    break;
                case POS:
                    summary.setPosMiningRwb(rwbAmount);
                    break;
                case BATTERY_SWAP:
                    summary.setBatterySwapRewardRwb(rwbAmount);
                    break;
            }

            // 累加总产出RWB
            BigDecimal existingTotal = summary.getTotalOutputRwb() != null ? summary.getTotalOutputRwb() : BigDecimal.ZERO;
            summary.setTotalOutputRwb(existingTotal.add(rwb));

            // 累加已同步RWB
            BigDecimal existingSynced = summary.getSyncedRwbBalance() != null ? summary.getSyncedRwbBalance() : BigDecimal.ZERO;
            summary.setSyncedRwbBalance(existingSynced.add(rwb));

            summary.setUpdateTime(LocalDateTime.now());
            if (isNew) {
                summary.setCreateTime(LocalDateTime.now());
            }

            saveOrUpdate(summary);
        } catch (Exception e) {
            log.error("保存RWB产出失败: driverId={}, date={}, error={}", driverId, calculateDate, e.getMessage());
        } finally {
            if (lock != null && lock.isHeldByCurrentThread()) {
                redissonLockUtil.unlock(lock);
            }
        }
    }

    @Override
    public Map<String, Object> getRwbStatsByDateRange(String startDate, String endDate) {
        return driverRwbSummaryMapper.selectRwbStatsByDateRange(startDate, endDate);
    }

    @Override
    public Map<String, Object> getRwbStatsTotal() {
        return driverRwbSummaryMapper.selectRwbStatsTotal();
    }

}
