package com.dr.driver.service.service.impl;

import com.dr.driver.common.common.constant.RedissonDistributedConstant;
import com.dr.driver.common.common.enums.TradeTypeEnum;
import com.dr.driver.common.common.util.RedissonLuaDistributedLockUtil;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.entity.DriverWalletTransactionLog;
import com.dr.driver.service.mapper.DriverUserMapper;
import com.dr.driver.service.service.DriverWalletTransactionLogService;
import com.dr.driver.service.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * 钱包服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WalletServiceImpl implements WalletService {

    private final DriverUserMapper driverUserMapper;
    private final RedissonLuaDistributedLockUtil redissonLockUtil;
    private final DriverWalletTransactionLogService driverWalletTransactionLogService;
    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean rechargeBalance(Long driverId, BigDecimal amount, String rechargeNo, String operationId) {
        log.info("充值余额开始: driverId={}, amount={}, rechargeNo={}, operationId={}", driverId, amount, rechargeNo, operationId);

        // 参数验证
        if (driverId == null || amount == null) {
            log.error("充值参数无效: driverId={}, amount={}", driverId, amount);
            return false;
        }
        
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            log.error("充值金额必须大于0: amount={}", amount);
            return false;
        }
        
        if (rechargeNo == null || rechargeNo.isEmpty()) {
            log.error("充值单号不能为空: driverId={}", driverId);
            return false;
        }
        
        if (rechargeNo.length() > 50) {
            log.error("充值单号过长: driverId={}, rechargeNoLength={}", driverId, rechargeNo.length());
            return false;
        }
        
        // 幂等性检查
        if (checkIdempotency(driverId, operationId)) {
            log.info("充值操作已执行，跳过重复操作: driverId={}, operationId={}", driverId, operationId);
            return true;
        }

        // 使用分布式锁保护余额更新
        String lockKey = String.format(RedissonDistributedConstant.DRIVER_WALLET_LOCK_KEY, driverId);
        // 使用公平锁，防止线程饥饿
        RLock lock = null;
        int retryCount = 3;
        int currentRetry = 0;
        
        while (lock == null && currentRetry < retryCount) {
            currentRetry++;
            log.debug("尝试获取司机钱包锁，第{}次尝试，lockKey={}, driverId={}", currentRetry, lockKey, driverId);
            // 动态调整锁超时时间，根据操作类型和金额大小
            long lockTimeout = calculateLockTimeout(amount, TradeTypeEnum.RECHARGE.getCode()); // 使用传入的交易类型
            lock = redissonLockUtil.tryLock(lockKey, 5, lockTimeout, TimeUnit.SECONDS);
            
            if (lock == null && currentRetry < retryCount) {
                // 重试间隔，避免立即重试导致的锁竞争
                try {
                    Thread.sleep(100L * currentRetry);
                } catch (InterruptedException e) {
                    log.error("获取锁重试等待被中断", e);
                    Thread.currentThread().interrupt();
                }
            }
        }
        
        if (lock == null) {
            log.error("获取司机钱包锁失败，无法更新钱包金额，司机id:{}, rechargeNo={}, 已尝试{}次", driverId, rechargeNo, retryCount);
            throw new RuntimeException("获取司机钱包锁失败，无法更新钱包金额");
        }
        
        // 记录锁获取成功，用于监控
        log.debug("获取司机钱包锁成功，lockKey={}, driverId={}", lockKey, driverId);
        
        try {
            // 重新查询司机信息（防止获取锁期间数据发生变化）
            DriverUser latestDriverUser = driverUserMapper.selectById(driverId);
            if (latestDriverUser == null) {
                log.error("司机不存在，无法更新钱包金额，司机id:{}, rechargeNo={}", driverId, rechargeNo);
                throw new RuntimeException("司机不存在，无法更新钱包金额");
            }

            // 更新司机钱包金额和充值总额
            BigDecimal frontAmount = latestDriverUser.getWalletAmountTotal() != null ? latestDriverUser.getWalletAmountTotal() : BigDecimal.ZERO;
            BigDecimal afterAmount = frontAmount.add(amount);
            latestDriverUser.setWalletAmountTotal(afterAmount);
            
            // 更新充值总额
            BigDecimal frontRechargeAmount = latestDriverUser.getRechargeAmountTotal() != null ? latestDriverUser.getRechargeAmountTotal() : BigDecimal.ZERO;
            BigDecimal afterRechargeAmount = frontRechargeAmount.add(amount);
            latestDriverUser.setRechargeAmountTotal(afterRechargeAmount);
            
            int updateResult = driverUserMapper.updateById(latestDriverUser);
            if (updateResult <= 0) {
                log.error("更新司机钱包金额失败，司机id:{}, rechargeNo={}", driverId, rechargeNo);
                throw new RuntimeException("更新司机钱包金额失败");
            }
            
            // 记录交易日志
            recordTransactionLog(driverId, amount, frontAmount, afterAmount, 0, "充值", rechargeNo);
            
            log.info("充值余额成功: driverId={}, amount={}, frontAmount={}, afterAmount={}, rechargeNo={}, operationId={}", driverId, amount, frontAmount, afterAmount, rechargeNo, operationId);
            return true;
        } catch (RuntimeException e) {
            log.error("充值余额异常: driverId={}, rechargeNo={}, error={}", driverId, rechargeNo, e.getMessage(), e);
            throw e;
        } catch (Exception e) {
            log.error("充值余额异常: driverId={}, rechargeNo={}, error={}", driverId, rechargeNo, e.getMessage(), e);
            throw new RuntimeException("充值余额异常", e);
        } finally {
            // 释放锁
            try {
                redissonLockUtil.unlock(lock);
                log.debug("释放司机钱包锁成功，司机id:{}", driverId);
            } catch (Exception e) {
                log.error("释放司机钱包锁失败，司机id:{}", driverId, e);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean withdrawBalance(Long driverId, BigDecimal amount, String withdrawNo, String operationId) {
        log.info("提现余额开始: driverId={}, amount={}, withdrawNo={}, operationId={}", driverId, amount, withdrawNo, operationId);

        // 参数验证
        if (driverId == null || amount == null) {
            log.error("提现参数无效: driverId={}, amount={}", driverId, amount);
            return false;
        }
        
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            log.error("提现金额必须大于0: amount={}", amount);
            return false;
        }
        
        if (withdrawNo == null || withdrawNo.isEmpty()) {
            log.error("提现单号不能为空: driverId={}", driverId);
            return false;
        }
        
        if (withdrawNo.length() > 50) {
            log.error("提现单号过长: driverId={}, withdrawNoLength={}", driverId, withdrawNo.length());
            return false;
        }
        
        // 幂等性检查
        if (checkIdempotency(driverId, operationId)) {
            log.info("提现操作已执行，跳过重复操作: driverId={}, operationId={}", driverId, operationId);
            return true;
        }

        // 使用分布式锁保护余额更新
        String lockKey = String.format(RedissonDistributedConstant.DRIVER_WALLET_LOCK_KEY, driverId);
        // 使用公平锁，防止线程饥饿
        RLock lock = null;
        int retryCount = 3;
        int currentRetry = 0;
        
        while (lock == null && currentRetry < retryCount) {
            currentRetry++;
            log.debug("尝试获取司机钱包锁，第{}次尝试，lockKey={}, driverId={}", currentRetry, lockKey, driverId);
            // 动态调整锁超时时间，根据操作类型和金额大小
            long lockTimeout = calculateLockTimeout(amount, 1); // 1=提现
            lock = redissonLockUtil.tryLock(lockKey, 5, lockTimeout, TimeUnit.SECONDS);
            
            if (lock == null && currentRetry < retryCount) {
                // 重试间隔，避免立即重试导致的锁竞争
                try {
                    Thread.sleep(100L * currentRetry);
                } catch (InterruptedException e) {
                    log.error("获取锁重试等待被中断", e);
                    Thread.currentThread().interrupt();
                }
            }
        }
        
        if (lock == null) {
            log.error("获取司机钱包锁失败，无法更新钱包金额，司机id:{}, withdrawNo={}, 已尝试{}次", driverId, withdrawNo, retryCount);
            throw new RuntimeException("获取司机钱包锁失败，无法更新钱包金额");
        }
        
        // 记录锁获取成功，用于监控
        log.debug("获取司机钱包锁成功，lockKey={}, driverId={}", lockKey, driverId);
        
        try {
            // 重新查询司机信息（防止获取锁期间数据发生变化）
            DriverUser latestDriverUser = driverUserMapper.selectById(driverId);
            if (latestDriverUser == null) {
                log.error("司机不存在，无法更新钱包金额，司机id:{}, withdrawNo={}", driverId, withdrawNo);
                throw new RuntimeException("司机不存在，无法更新钱包金额");
            }

            // 验证余额是否充足
            BigDecimal currentWalletAmount = latestDriverUser.getWalletAmountTotal() != null ? latestDriverUser.getWalletAmountTotal() : BigDecimal.ZERO;
            if (currentWalletAmount.compareTo(amount) < 0) {
                log.error("余额不足，无法完成提现，司机id:{}, 当前余额:{}, 提现金额:{}, withdrawNo={}", driverId, currentWalletAmount, amount, withdrawNo);
                throw new RuntimeException("余额不足，无法完成提现");
            }

            // 更新司机钱包金额和提现总额
            BigDecimal afterAmount = currentWalletAmount.subtract(amount);
            latestDriverUser.setWalletAmountTotal(afterAmount);
            
            // 更新提现总额
            BigDecimal frontWithdrawAmount = latestDriverUser.getWithdrawAmountTotal() != null ? latestDriverUser.getWithdrawAmountTotal() : BigDecimal.ZERO;
            BigDecimal afterWithdrawAmount = frontWithdrawAmount.add(amount);
            latestDriverUser.setWithdrawAmountTotal(afterWithdrawAmount);
            
            int updateResult = driverUserMapper.updateById(latestDriverUser);
            if (updateResult <= 0) {
                log.error("更新司机钱包金额失败，司机id:{}, withdrawNo={}", driverId, withdrawNo);
                throw new RuntimeException("更新司机钱包金额失败");
            }
            
            // 记录交易日志
            recordTransactionLog(driverId, amount.negate(), currentWalletAmount, afterAmount, 1, "提现", null);
            
            log.info("提现余额成功: driverId={}, amount={}, frontAmount={}, afterAmount={}, withdrawNo={}, operationId={}", driverId, amount, currentWalletAmount, afterAmount, withdrawNo, operationId);
            return true;
        } catch (RuntimeException e) {
            log.error("提现余额异常: driverId={}, withdrawNo={}, error={}", driverId, withdrawNo, e.getMessage(), e);
            throw e;
        } catch (Exception e) {
            log.error("提现余额异常: driverId={}, withdrawNo={}, error={}", driverId, withdrawNo, e.getMessage(), e);
            throw new RuntimeException("提现余额异常", e);
        } finally {
            // 释放锁
            try {
                redissonLockUtil.unlock(lock);
                log.debug("释放司机钱包锁成功，司机id:{}，withdrawNo:{}", driverId, withdrawNo);
            } catch (Exception e) {
                log.error("释放司机钱包锁失败，司机id:{}", driverId, e);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addWalletAmountTotalBalance(Long driverId, BigDecimal amount, String remark, Integer transactionType, String operationId) {
        log.info("增加钱包余额开始: driverId={}, amount={}, remark={}, transactionType={}, operationId={}", driverId, amount, remark, transactionType, operationId);

        // 参数验证
        if (driverId == null || amount == null) {
            log.error("增加余额参数无效: driverId={}, amount={}", driverId, amount);
            return false;
        }
        
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            log.error("增加金额必须大于0: amount={}", amount);
            return false;
        }
        
        if (remark == null || remark.isEmpty()) {
            log.error("备注不能为空: driverId={}", driverId);
            return false;
        }
        
        if (remark.length() > 100) {
            log.error("备注过长: driverId={}, remarkLength={}", driverId, remark.length());
            return false;
        }
        
        if (transactionType == null || transactionType < 0 || transactionType > 5) {
            log.error("交易类型无效: driverId={}, transactionType={}", driverId, transactionType);
            return false;
        }
        
        // 幂等性检查
        if (checkIdempotency(driverId, operationId)) {
            log.info("增加钱包余额操作已执行，跳过重复操作: driverId={}, operationId={}", driverId, operationId);
            return true;
        }

        // 使用分布式锁保护余额更新
        String lockKey = String.format(RedissonDistributedConstant.DRIVER_WALLET_LOCK_KEY, driverId);
        // 使用公平锁，防止线程饥饿
        RLock lock = null;
        int retryCount = 3;
        int currentRetry = 0;
        
        while (lock == null && currentRetry < retryCount) {
            currentRetry++;
            log.debug("尝试获取司机钱包锁，第{}次尝试，lockKey={}, driverId={}", currentRetry, lockKey, driverId);
            // 动态调整锁超时时间，根据操作类型和金额大小
            long lockTimeout = calculateLockTimeout(amount, transactionType); // 使用传入的交易类型
            lock = redissonLockUtil.tryLock(lockKey, 5, lockTimeout, TimeUnit.SECONDS);
            
            if (lock == null && currentRetry < retryCount) {
                // 重试间隔，避免立即重试导致的锁竞争
                try {
                    Thread.sleep(100L * currentRetry);
                } catch (InterruptedException e) {
                    log.error("获取锁重试等待被中断", e);
                    Thread.currentThread().interrupt();
                }
            }
        }
        
        if (lock == null) {
            log.error("获取司机钱包锁失败，无法增加钱包金额，司机id:{}, remark={}, 已尝试{}次", driverId, remark, retryCount);
            throw new RuntimeException("获取司机钱包锁失败，无法增加钱包金额");
        }
        
        // 记录锁获取成功，用于监控
        log.debug("获取司机钱包锁成功，lockKey={}, driverId={}", lockKey, driverId);
        
        try {
            // 重新查询司机信息（防止获取锁期间数据发生变化）
            DriverUser latestDriverUser = driverUserMapper.selectById(driverId);
            if (latestDriverUser == null) {
                log.error("司机不存在，无法增加钱包金额，司机id:{}, remark={}", driverId, remark);
                throw new RuntimeException("司机不存在，无法增加钱包金额");
            }

            // 增加钱包余额
            BigDecimal currentWalletAmount = latestDriverUser.getWalletAmountTotal() != null ? latestDriverUser.getWalletAmountTotal() : BigDecimal.ZERO;
            BigDecimal newWalletAmount = currentWalletAmount.add(amount);
            latestDriverUser.setWalletAmountTotal(newWalletAmount);
            
            int updateResult = driverUserMapper.updateById(latestDriverUser);
            if (updateResult <= 0) {
                log.error("更新司机钱包金额失败，司机id:{}, remark={}", driverId, remark);
                throw new RuntimeException("更新司机钱包金额失败");
            }
            
            // 记录交易日志
            recordTransactionLog(driverId, amount, currentWalletAmount, newWalletAmount, transactionType, remark, null);
            
            log.info("增加钱包余额成功: driverId={}, amount={}, currentWalletAmount={}, newWalletAmount={}, remark={}, transactionType={}, operationId={}", driverId, amount, currentWalletAmount, newWalletAmount, remark, transactionType, operationId);
            return true;
        } catch (RuntimeException e) {
            log.error("增加钱包余额异常: driverId={}, remark={}, error={}", driverId, remark, e.getMessage(), e);
            throw e;
        } catch (Exception e) {
            log.error("增加钱包余额异常: driverId={}, remark={}, error={}", driverId, remark, e.getMessage(), e);
            throw new RuntimeException("增加钱包余额异常", e);
        } finally {
            // 释放锁
            try {
                redissonLockUtil.unlock(lock);
                log.debug("释放司机钱包锁成功，司机id:{}，remark:{}", driverId, remark);
            } catch (Exception e) {
                log.error("释放司机钱包锁失败，司机id:{}", driverId, e);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean subtractWalletAmountTotalBalance(Long driverId, BigDecimal amount, String remark, Integer transactionType, String operationId) {
        log.info("减少钱包余额开始: driverId={}, amount={}, remark={}, transactionType={}, operationId={}", driverId, amount, remark, transactionType, operationId);

        // 参数验证
        if (driverId == null || amount == null) {
            log.error("减少余额参数无效: driverId={}, amount={}", driverId, amount);
            return false;
        }
        
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            log.error("减少金额必须大于0: amount={}", amount);
            return false;
        }
        
        if (remark == null || remark.isEmpty()) {
            log.error("备注不能为空: driverId={}", driverId);
            return false;
        }
        
        if (remark.length() > 100) {
            log.error("备注过长: driverId={}, remarkLength={}", driverId, remark.length());
            return false;
        }
        
        if (transactionType == null || transactionType < 0 || transactionType > 5) {
            log.error("交易类型无效: driverId={}, transactionType={}", driverId, transactionType);
            return false;
        }
        
        // 幂等性检查
        if (checkIdempotency(driverId, operationId)) {
            log.info("减少钱包余额操作已执行，跳过重复操作: driverId={}, operationId={}", driverId, operationId);
            return true;
        }

        // 使用分布式锁保护余额更新
        String lockKey = String.format(RedissonDistributedConstant.DRIVER_WALLET_LOCK_KEY, driverId);
        // 使用公平锁，防止线程饥饿
        RLock lock = null;
        int retryCount = 3;
        int currentRetry = 0;
        
        while (lock == null && currentRetry < retryCount) {
            currentRetry++;
            log.debug("尝试获取司机钱包锁，第{}次尝试，lockKey={}, driverId={}", currentRetry, lockKey, driverId);
            // 动态调整锁超时时间，根据操作类型和金额大小
            long lockTimeout = calculateLockTimeout(amount, transactionType); // 使用传入的交易类型
            lock = redissonLockUtil.tryLock(lockKey, 5, lockTimeout, TimeUnit.SECONDS);
            
            if (lock == null && currentRetry < retryCount) {
                // 重试间隔，避免立即重试导致的锁竞争
                try {
                    Thread.sleep(100L * currentRetry);
                } catch (InterruptedException e) {
                    log.error("获取锁重试等待被中断", e);
                    Thread.currentThread().interrupt();
                }
            }
        }
        
        if (lock == null) {
            log.error("获取司机钱包锁失败，无法减少钱包金额，司机id:{}, remark={}, 已尝试{}次", driverId, remark, retryCount);
            throw new RuntimeException("获取司机钱包锁失败，无法减少钱包金额");
        }
        
        // 记录锁获取成功，用于监控
        log.debug("获取司机钱包锁成功，lockKey={}, driverId={}", lockKey, driverId);
        
        try {
            // 重新查询司机信息（防止获取锁期间数据发生变化）
            DriverUser latestDriverUser = driverUserMapper.selectById(driverId);
            if (latestDriverUser == null) {
                log.error("司机不存在，无法减少钱包金额，司机id:{}, remark={}", driverId, remark);
                throw new RuntimeException("司机不存在，无法减少钱包金额");
            }

            // 验证余额是否充足
            BigDecimal currentWalletAmount = latestDriverUser.getWalletAmountTotal() != null ? latestDriverUser.getWalletAmountTotal() : BigDecimal.ZERO;
            if (currentWalletAmount.compareTo(amount) < 0) {
                log.error("余额不足，无法减少钱包金额，司机id:{}, 当前余额:{}, 减少金额:{}, remark={}", driverId, currentWalletAmount, amount, remark);
                throw new RuntimeException("余额不足，无法减少钱包金额");
            }

            // 减少钱包余额
            BigDecimal newWalletAmount = currentWalletAmount.subtract(amount);
            latestDriverUser.setWalletAmountTotal(newWalletAmount);
            
            int updateResult = driverUserMapper.updateById(latestDriverUser);
            if (updateResult <= 0) {
                log.error("更新司机钱包金额失败，司机id:{}, remark={}", driverId, remark);
                throw new RuntimeException("更新司机钱包金额失败");
            }
            
            // 记录交易日志
            recordTransactionLog(driverId, amount.negate(), currentWalletAmount, newWalletAmount, transactionType, remark, null);
            
            log.info("减少钱包余额成功: driverId={}, amount={}, currentWalletAmount={}, newWalletAmount={}, remark={}, transactionType={}, operationId={}", driverId, amount, currentWalletAmount, newWalletAmount, remark, transactionType, operationId);
            return true;
        } catch (RuntimeException e) {
            log.error("减少钱包余额异常: driverId={}, remark={}, error={}", driverId, remark, e.getMessage(), e);
            throw e;
        } catch (Exception e) {
            log.error("减少钱包余额异常: driverId={}, remark={}, error={}", driverId, remark, e.getMessage(), e);
            throw new RuntimeException("减少钱包余额异常", e);
        } finally {
            // 释放锁
            try {
                redissonLockUtil.unlock(lock);
                log.debug("释放司机钱包锁成功，司机id:{}，remark:{}", driverId, remark);
            } catch (Exception e) {
                log.error("释放司机钱包锁失败，司机id:{}，remark:{}", driverId, remark, e);
            }
        }
    }

    @Override
    public DriverUser getDriverUser(Long driverId) {
        return driverUserMapper.selectById(driverId);
    }

    /**
     * 计算锁超时时间
     * @param amount 交易金额
     * @param transactionType 交易类型
     * @return 锁超时时间（秒）
     */
    private long calculateLockTimeout(BigDecimal amount, Integer transactionType) {
        // 基础超时时间
        long baseTimeout = 30;
        
        // 根据金额大小调整超时时间
        if (amount.compareTo(new BigDecimal(10000)) > 0) {
            // 大额交易，增加超时时间
            baseTimeout = 60;
        } else if (amount.compareTo(new BigDecimal(1000)) > 0) {
            // 中等金额交易
            baseTimeout = 45;
        }
        
        // 根据交易类型调整超时时间
        switch (transactionType) {
            case 0: // 充值
                // 充值交易通常较快
                break;
            case 1: // 提现
                // 提现交易可能涉及更多验证
                baseTimeout += 10;
                break;
            case 2: // 租车
                // 租车交易可能涉及更多业务逻辑
                baseTimeout += 15;
                break;
            default:
                // 其他交易类型
                break;
        }
        
        return baseTimeout;
    }

    /**
     * 幂等性检查
     * @param driverId 司机ID
     * @param operationId 操作唯一标识
     * @return true 表示操作未执行过，可以继续执行；false 表示操作已执行过，跳过重复执行
     */
    private boolean checkIdempotency(Long driverId, String operationId) {
        // 边界情况检查
        if (driverId == null) {
            log.error("司机ID为空，无法进行幂等性检查");
            return false; // 允许操作继续执行，避免因参数错误导致业务中断
        }
        
        if (operationId == null || operationId.isEmpty()) {
            // 如果没有提供操作标识，跳过幂等性检查
            log.warn("操作标识为空，跳过幂等性检查: driverId={}", driverId);
            return false; // 允许操作继续执行
        }
        
        // 操作标识格式验证
        if (operationId.length() > 100) {
            log.warn("操作标识过长，可能存在安全风险: driverId={}, operationIdLength={}", driverId, operationId.length());
            return false; // 允许操作继续执行
        }
        
        // 使用 Redis 存储操作标识，确保幂等性
        String idempotencyKey = String.format("wallet:idempotency:%s:%s", driverId, operationId);
        
        try {
            // 使用 Redisson 分布式锁来确保原子操作
            String lockKey = idempotencyKey + ":lock";
            RLock idempotencyLock = redissonLockUtil.tryLock(lockKey, 5, 5, TimeUnit.SECONDS);
            
            if (idempotencyLock == null) {
                log.warn("获取幂等性检查锁失败，跳过幂等性检查: driverId={}, operationId={}", driverId, operationId);
                return false; // 允许操作继续执行
            }
            
            try {
                // 检查操作是否已执行过
                Object existingValue = redisTemplate.opsForValue().get(idempotencyKey);
                if (existingValue != null) {
                    log.info("操作已执行过，跳过重复操作: driverId={}, operationId={}", driverId, operationId);
                    return true; // 操作已执行过，跳过重复执行
                }
                
                // 标记操作已执行，设置过期时间为 24 小时
                redisTemplate.opsForValue().set(idempotencyKey, "1", 24, TimeUnit.HOURS);
                log.info("标记操作已执行: driverId={}, operationId={}", driverId, operationId);
                return false; // 操作未执行过，可以继续执行
            } finally {
                try {
                    redissonLockUtil.unlock(idempotencyLock);
                    log.debug("释放幂等性检查锁成功: driverId={}, operationId={}", driverId, operationId);
                } catch (Exception e) {
                    log.error("释放幂等性检查锁失败: driverId={}, operationId={}, error={}", driverId, operationId, e.getMessage(), e);
                }
            }
        } catch (Exception e) {
            log.error("幂等性检查异常: driverId={}, operationId={}, error={}", driverId, operationId, e.getMessage(), e);
            // 幂等性检查失败时，允许操作继续执行，避免因 Redis 故障导致业务中断
            return false;
        }
    }

    /**
     * 记录钱包交易日志
     *
     * @param driverId        司机ID
     * @param amount          交易金额
     * @param frontAmount     交易前金额
     * @param afterAmount     交易后金额
     * @param transactionType 交易类型
     * @param remark          备注
     * @param rechargeNo      充值单号（可选）
     */
    private void recordTransactionLog(Long driverId, BigDecimal amount, BigDecimal frontAmount, BigDecimal afterAmount,
                                      Integer transactionType, String remark, String rechargeNo) {
        try {
            DriverWalletTransactionLog transactionLog = new DriverWalletTransactionLog();
            transactionLog.setDriverId(driverId);
            transactionLog.setAmount(amount);
            transactionLog.setFrontAmount(frontAmount);
            transactionLog.setAfterAmount(afterAmount);
            transactionLog.setTransactionType(transactionType);
            transactionLog.setTransactionStatus(1);
            transactionLog.setRemark(remark);
            transactionLog.setRechargeNo(rechargeNo);
            transactionLog.setCreateTime(LocalDateTime.now());
            transactionLog.setUpdateTime(LocalDateTime.now());
            
            driverWalletTransactionLogService.save(transactionLog);
            log.info("记录钱包交易日志成功: driverId={}, transactionType={}, amount={}", driverId, transactionType, amount);
        } catch (Exception e) {
            log.error("记录钱包交易日志失败: driverId={}, error={}", driverId, e.getMessage(), e);
            // 日志记录失败不影响主流程
        }
    }

}
