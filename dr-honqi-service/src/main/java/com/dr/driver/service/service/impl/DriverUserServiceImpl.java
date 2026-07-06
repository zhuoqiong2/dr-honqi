package com.dr.driver.service.service.impl;

import com.dr.driver.common.common.constant.RedissonDistributedConstant;
import com.dr.driver.common.common.enums.AccountStatusEnum;
import com.dr.driver.common.common.util.RedissonLuaDistributedLockUtil;
import com.dr.driver.service.entity.DriverRwbTransactionLog;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.mapper.DriverUserMapper;
import com.dr.driver.service.service.DriverRwbTransactionLogService;
import com.dr.driver.service.service.DriverUserService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * <p>
 * 司机信息表 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-13
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverUserServiceImpl extends ServiceImpl<DriverUserMapper, DriverUser> implements DriverUserService {

    private final DriverUserMapper driverUserMapper;
    private final DriverRwbTransactionLogService driverRwbTransactionLogService;
    private final RedissonLuaDistributedLockUtil redissonLockUtil;

    @Override
    public boolean existsUsername(String username) {
        return lambdaQuery()
                .eq(DriverUser::getUsername, username)
                .count() > 0;
    }

    @Override
    public boolean existsPhone(String phone) {
        return lambdaQuery()
                .eq(DriverUser::getPhone, phone)
                .count() > 0;
    }

    @Override
    public DriverUser getByPhone(String phone) {
        return lambdaQuery()
                .eq(DriverUser::getPhone, phone)
                .one();
    }

    @Override
    public boolean cancelAccount(Long userId) {
        DriverUser user = getById(userId);
        if (user == null) {
            log.warn("用户不存在，userId: {}", userId);
            return false;
        }
        user.setAccountStatus(AccountStatusEnum.CANCELLED.getCode());
        user.setUpdateTime(java.time.LocalDateTime.now());
        boolean updated = updateById(user);
        if (updated) {
            log.info("用户 {} 账号已注销", userId);
        }
        return updated;
    }

    @Override
    public DriverUser getByUsername(String username) {
        return lambdaQuery()
                .eq(DriverUser::getUsername, username)
                .one();
    }

    @Override
    public List<DriverUser> getUserAccountStatusList() {
        return driverUserMapper.getUserAccountStatusList();
    }

    @Override
    public boolean additionRwbToUserBalance(Long driverId, BigDecimal rwbAmount, Integer transactionType, String transactionDate, String remark) {
        if (rwbAmount == null || rwbAmount.compareTo(BigDecimal.ZERO) <= 0) {
            log.warn("增加RWB数量必须大于0，driverId: {}, amount: {}", driverId, rwbAmount);
            return false;
        }

        // 分布式锁
        String lockKey = String.format(RedissonDistributedConstant.RWB_DISTRIBUTE_LOCK_KEY, driverId);
        RLock lock = null;
        try {
            lock = redissonLockUtil.tryLock(lockKey, 5, 30, TimeUnit.SECONDS);
            if (lock == null) {
                log.error("司机 {} 获取分布式锁失败", driverId);
                return false;
            }

            // 查询当前余额
            DriverUser currentUser = getById(driverId);
            BigDecimal currentBalance = currentUser != null ? currentUser.getRwbBalance() : BigDecimal.ZERO;

            // 四舍五入取整
            int amount = rwbAmount.setScale(0, RoundingMode.HALF_UP).intValue();
            // 数据库原子更新
            int rows = driverUserMapper.incrementRwbBalance(driverId, amount);

            if (rows > 0) {
                // 查询更新后的余额
                DriverUser driver = getById(driverId);
                BigDecimal newBalance = driver.getRwbBalance();

                // 记录流水
                recordRwbTransactionLog(driverId, rwbAmount, currentBalance, newBalance, transactionType, transactionDate, remark);

                log.info("【RWB增加】司机{} 变动前余额: {}, 增加: {}, 变动后余额: {}", driverId, currentBalance, rwbAmount, newBalance);
                return true;
            } else {
                log.error("司机 {} 数据库更新失败", driverId);
                return false;
            }
        } catch (Exception e) {
            log.error("司机 {} RWB增加异常: {}", driverId, e.getMessage(), e);
            return false;
        } finally {
            if (lock != null && lock.isHeldByCurrentThread()) {
                redissonLockUtil.unlock(lock);
            }
        }
    }

    @Override
    public boolean subtractionRwbToUserBalance(Long driverId, BigDecimal rwbAmount, Integer transactionType, String transactionDate, String remark) {
        if (rwbAmount == null || rwbAmount.compareTo(BigDecimal.ZERO) <= 0) {
            log.warn("扣减RWB数量必须大于0，driverId: {}, amount: {}", driverId, rwbAmount);
            return false;
        }

        // 分布式锁
        String lockKey = String.format(RedissonDistributedConstant.RWB_DISTRIBUTE_LOCK_KEY, driverId);
        RLock lock = null;
        try {
            lock = redissonLockUtil.tryLock(lockKey, 5, 30, TimeUnit.SECONDS);
            if (lock == null) {
                log.error("司机 {} 获取分布式锁失败", driverId);
                return false;
            }

            // 查询当前余额，检查是否足够
            DriverUser currentUser = getById(driverId);
            BigDecimal currentBalance = currentUser != null ? currentUser.getRwbBalance() : BigDecimal.ZERO;

            // 检查余额是否足够
            if (currentBalance.compareTo(rwbAmount) < 0) {
                log.warn("司机 {} RWB余额不足，当前余额: {}, 需要扣减: {}", driverId, currentBalance, rwbAmount);
                return false;
            }

            // 四舍五入取整
            int amount = rwbAmount.setScale(0, RoundingMode.HALF_UP).intValue();
            // 数据库原子更新（使用BigDecimal negate方法）
            int rows = driverUserMapper.incrementRwbBalance(driverId, rwbAmount.negate().intValue());
            // 增加累计使用量
            driverUserMapper.incrementRwbUsedBalance(driverId, rwbAmount.intValue());

            if (rows > 0) {
                // 查询更新后的余额
                DriverUser driver = getById(driverId);
                BigDecimal newBalance = driver.getRwbBalance();

                // 记录流水
                recordRwbTransactionLog(driverId, rwbAmount.negate(), currentBalance, newBalance, transactionType, transactionDate, remark);

                log.info("【RWB扣减】司机{} 变动前余额: {}, 扣减: {}, 变动后余额: {}", driverId, currentBalance, rwbAmount, newBalance);
                return true;
            } else {
                log.error("司机 {} 数据库更新失败", driverId);
                return false;
            }
        } catch (Exception e) {
            log.error("司机 {} RWB扣减异常: {}", driverId, e.getMessage(), e);
            return false;
        } finally {
            if (lock != null && lock.isHeldByCurrentThread()) {
                redissonLockUtil.unlock(lock);
            }
        }
    }

    /**
     * 记录RWB流水
     */
    private void recordRwbTransactionLog(Long driverId, BigDecimal rwbAmount, BigDecimal frontBalance, BigDecimal afterBalance,
                                         Integer transactionType, String transactionDate, String remark) {
        if (driverRwbTransactionLogService == null) {
            return;
        }
        driverRwbTransactionLogService.createLog(driverId, rwbAmount, frontBalance, afterBalance,
                transactionType, transactionDate, remark);
    }

    @Override
    public Map<String, Long> countNewDriversByDateRanges(LocalDateTime todayStart, LocalDateTime todayEnd,
                                                          LocalDateTime yesterdayStart, LocalDateTime yesterdayEnd,
                                                          LocalDateTime dayBeforeYesterdayStart, LocalDateTime dayBeforeYesterdayEnd,
                                                          LocalDateTime firstDayOfMonthStart, LocalDateTime firstDayOfMonthEnd) {
        return driverUserMapper.countNewDriversByDateRanges(todayStart, todayEnd, yesterdayStart, yesterdayEnd,
                dayBeforeYesterdayStart, dayBeforeYesterdayEnd, firstDayOfMonthStart, firstDayOfMonthEnd);
    }
}