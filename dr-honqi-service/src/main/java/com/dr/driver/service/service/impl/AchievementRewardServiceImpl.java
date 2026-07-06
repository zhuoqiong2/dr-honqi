package com.dr.driver.service.service.impl;

import com.dr.driver.common.common.enums.RwbTransactionTypeEnum;
import com.dr.driver.common.common.util.RedissonLuaDistributedLockUtil;
import com.dr.driver.service.entity.DriverRwbSummary;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.service.AchievementRewardService;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.DriverRwbSummaryService;
import com.dr.driver.service.service.DriverRwbTransactionLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AchievementRewardServiceImpl implements AchievementRewardService {

    private final DriverUserService driverUserService;
    private final DriverRwbSummaryService rwbSummaryService;
    private final DriverRwbTransactionLogService driverRwbTransactionLogService;
    private final RedissonLuaDistributedLockUtil redissonLockUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean grantAchievementReward(Long driverId, String achievementCode, Integer rwbReward) {
        if (driverId == null || achievementCode == null || rwbReward == null || rwbReward <= 0) {
            log.warn("参数无效: driverId={}, achievementCode={}, rwbReward={}", driverId, achievementCode, rwbReward);
            return false;
        }

        // 获取分布式锁，防止重复领取
        String lockKey = "achievement:claim:" + driverId + ":" + achievementCode;
        RLock lock = null;
        try {
            lock = redissonLockUtil.tryLock(lockKey, 5, 30, TimeUnit.SECONDS);
            if (lock == null) {
                log.warn("获取成就领取锁失败: driverId={}, achievementCode={}", driverId, achievementCode);
                return false;
            }

            BigDecimal rewardAmount = new BigDecimal(rwbReward);

            // 增加RWB余额
            boolean addResult = driverUserService.additionRwbToUserBalance(
                    driverId, rewardAmount, RwbTransactionTypeEnum.ACHIEVEMENT_REWARD.getCode(), LocalDate.now().toString(), RwbTransactionTypeEnum.ACHIEVEMENT_REWARD.getMessage());
            if (!addResult) {
                log.error("发放RWB余额失败: driverId={}, achievementCode={}, reward={}", driverId, achievementCode, rwbReward);
                return false;
            }

            // 记录到RWB每日产出表（成就奖励）
            recordAchievementRewardRwb(driverId, achievementCode, rewardAmount);

            log.info("发放成就奖励成功: driverId={}, achievementCode={}, reward={}", driverId, achievementCode, rwbReward);
            return true;
        } catch (Exception e) {
            log.error("发放成就奖励异常: driverId={}, achievementCode={}, error={}", driverId, achievementCode, e.getMessage(), e);
            return false;
        } finally {
            if (lock != null && lock.isHeldByCurrentThread()) {
                redissonLockUtil.unlock(lock);
            }
        }
    }

    @Override
    public BigDecimal getRwbBalance(Long driverId) {
        DriverUser user = driverUserService.getById(driverId);
        if (user == null || user.getRwbBalance() == null) {
            return BigDecimal.ZERO;
        }
        return user.getRwbBalance();
    }

    /**
     * 记录成就奖励到RWB汇总表
     */
    private void recordAchievementRewardRwb(Long driverId, String achievementCode, BigDecimal rewardAmount) {
        try {
            String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            // 直接更新RWB汇总表
            updateRwbSummaryToday(driverId, today, rewardAmount);
            log.info("记录成就奖励到RWB汇总表: driverId={}, achievementCode={}, reward={}",
                    driverId, achievementCode, rewardAmount);
        } catch (Exception e) {
            log.error("记录成就奖励到RWB汇总表失败: driverId={}, achievementCode={}, error={}",
                    driverId, achievementCode, e.getMessage(), e);
        }
    }

    /**
     * 更新RWB汇总表（当天生效）
     */
    private void updateRwbSummaryToday(Long driverId, String date, BigDecimal rewardAmount) {
        try {
            DriverRwbSummary existingSummary = rwbSummaryService.getByDriverIdAndDate(driverId, date);
            if (existingSummary != null) {
                // 累加成就奖励
                Integer existingReward = existingSummary.getAchievementRewardRwb();
                Integer newReward = (existingReward != null ? existingReward : 0) + rewardAmount.intValue();
                existingSummary.setAchievementRewardRwb(newReward);

                // 重新计算总收入RWB
                BigDecimal totalIncome = existingSummary.getTotalIncomeRwb() != null ? existingSummary.getTotalIncomeRwb() : BigDecimal.ZERO;
                existingSummary.setTotalIncomeRwb(totalIncome.add(rewardAmount));

                // 累加已同步RWB到钱包
                BigDecimal existingSynced = existingSummary.getSyncedRwbBalance() != null ? existingSummary.getSyncedRwbBalance() : BigDecimal.ZERO;
                existingSummary.setSyncedRwbBalance(existingSynced.add(rewardAmount));

                rwbSummaryService.updateById(existingSummary);
                log.info("更新RWB汇总表(成就奖励): driverId={}, date={}, reward={}, synced={}", driverId, date, rewardAmount, existingSynced.add(rewardAmount));
            } else {
                // 创建新的汇总记录
                DriverRwbSummary summary = new DriverRwbSummary();
                summary.setDriverId(driverId);
                summary.setCalculateDate(date);
                // 设置司机信息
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
                summary.setAchievementRewardRwb(rewardAmount.intValue());
                summary.setTotalOutputRwb(BigDecimal.ZERO);
                summary.setTotalIncomeRwb(rewardAmount);
                summary.setSyncedRwbBalance(rewardAmount);
                summary.setLevelMultiplier(BigDecimal.ONE);
                summary.setQualityCoefficient(BigDecimal.ONE);
                summary.setContinuousSafeMileage(BigDecimal.ZERO);
                summary.setCreateTime(LocalDateTime.now());
                summary.setUpdateTime(LocalDateTime.now());
                rwbSummaryService.save(summary);
                log.info("创建RWB汇总记录(成就奖励): driverId={}, date={}, reward={}", driverId, date, rewardAmount);
            }
        } catch (Exception e) {
            log.error("更新RWB汇总表失败: driverId={}, date={}, error={}", driverId, date, e.getMessage());
        }
    }
}
