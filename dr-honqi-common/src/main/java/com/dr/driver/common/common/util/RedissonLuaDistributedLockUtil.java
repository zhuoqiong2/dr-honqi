package com.dr.driver.common.common.util;

import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Redisson + Lua 分布式锁工具类
 * 特性：
 * 1. 基于 Redisson 实现基础锁能力（可重入、自动续期、公平锁）
 * 2. 结合 Lua 脚本增强原子性操作（如带条件释放锁、锁状态校验）
 * 3. 支持非阻塞获取、阻塞获取、带条件释放等多场景
 */
@Component
public class RedissonLuaDistributedLockUtil {

    // 锁键前缀（区分业务）
    private static final String LOCK_KEY_PREFIX = "redisson:lock:";

    @Autowired
    private RedissonClient redissonClient;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    // ==================== Lua 脚本（增强原子操作） ====================

    /**
     * 带条件释放锁：仅当锁值匹配且满足自定义条件时释放
     * 适用于：需要校验业务状态后再释放锁的场景（如"订单支付成功才释放库存锁"）
     */
    private static final String CONDITIONAL_RELEASE_LUA =
            "local lockValue = redis.call('get', KEYS[1]) " +
                    "if lockValue == ARGV[1] then " +  // 校验锁归属
                    "   if ARGV[2] == '1' then " +      // 自定义条件（示例：1=允许释放）
                    "       return redis.call('del', KEYS[1]) " +
                    "   end " +
                    "end " +
                    "return 0";

    /**
     * 校验锁状态并返回剩余时间：用于监控锁状态
     */
    private static final String CHECK_LOCK_STATUS_LUA =
            "local lockValue = redis.call('get', KEYS[1]) " +
                    "if lockValue == ARGV[1] then " +
                    "   return redis.call('pttl', KEYS[1]) " +  // 返回剩余毫秒数
                    "end " +
                    "return -1";  // 锁不存在或不归属当前线程

    // 初始化Lua脚本
    private final DefaultRedisScript<Long> conditionalReleaseScript;
    private final DefaultRedisScript<Long> checkLockStatusScript;

    public RedissonLuaDistributedLockUtil() {
        conditionalReleaseScript = new DefaultRedisScript<>(CONDITIONAL_RELEASE_LUA, Long.class);
        checkLockStatusScript = new DefaultRedisScript<>(CHECK_LOCK_STATUS_LUA, Long.class);
    }

    // ==================== 核心锁方法（多场景支持） ====================

    /**
     * 场景1：非阻塞获取锁（默认非公平锁）
     * @param businessKey 业务键（如"order:1001"）
     * @param waitTime 等待时间（获取锁的最大等待时长）
     * @param leaseTime 锁持有时间（-1表示自动续期）
     * @param unit 时间单位
     * @return 锁对象（需调用unlock释放）
     */
    public RLock tryLock(String businessKey, long waitTime, long leaseTime, TimeUnit unit) {
        String lockKey = getFullLockKey(businessKey);
        RLock lock = redissonClient.getLock(lockKey);
        try {
            // 尝试获取锁：Redisson原生方法（已保证原子性）
            boolean acquired = lock.tryLock(waitTime, leaseTime, unit);
            return acquired ? lock : null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    /**
     * 场景2：阻塞获取锁（一直等待直到获取，默认非公平锁）
     * @param businessKey 业务键
     * @param leaseTime 锁持有时间（-1表示自动续期）
     * @param unit 时间单位
     * @return 锁对象
     */
    public RLock lock(String businessKey, long leaseTime, TimeUnit unit) {
        String lockKey = getFullLockKey(businessKey);
        RLock lock = redissonClient.getLock(lockKey);
        lock.lock(leaseTime, unit);  // Redisson阻塞获取锁
        return lock;
    }

    /**
     * 场景3：获取公平锁（避免线程饥饿，适合长任务场景）
     * @param businessKey 业务键
     * @param leaseTime 锁持有时间
     * @param unit 时间单位
     * @return 公平锁对象
     */
    public RLock fairLock(String businessKey, long leaseTime, TimeUnit unit) {
        String lockKey = getFullLockKey(businessKey);
        RLock fairLock = redissonClient.getFairLock(lockKey);
        fairLock.lock(leaseTime, unit);
        return fairLock;
    }

    /**
     * 场景4：带条件释放锁（通过Lua脚本实现原子性条件判断）
     * @param lock 锁对象
     * @param condition 是否允许释放（true=允许释放）
     * @return 是否释放成功
     */
    public boolean conditionalUnlock(RLock lock, boolean condition) {
        if (lock == null || !lock.isHeldByCurrentThread()) {
            return false;
        }
        String lockKey = lock.getName();
        String lockValue = getLockValue(lock);  // Redisson锁值格式："{"uuid":"xxx","threadId":xxx}"

        // 执行Lua脚本：仅当锁归属当前线程且condition=true时释放
        Long result = redisTemplate.execute(
                conditionalReleaseScript,
                Collections.singletonList(lockKey),
                lockValue,
                condition ? "1" : "0"  // 传递条件参数
        );
        return result != null && result == 1;
    }

    /**
     * 场景5：常规释放锁（直接释放，Redisson原生方法）
     * @param lock 锁对象
     */
    public void unlock(RLock lock) {
        if (lock == null || !lock.isHeldByCurrentThread()) {
            return;
        }
        lock.unlock();  // Redisson原生释放（已处理可重入性）
    }

    /**
     * 场景6：检查锁状态（获取剩余持有时间）
     * @param lock 锁对象
     * @return 剩余时间（毫秒）：-1=锁不存在/不归属当前线程，-2=永久锁
     */
    public long checkLockRemainingTime(RLock lock) {
        if (lock == null || !lock.isHeldByCurrentThread()) {
            return -1;
        }
        String lockKey = lock.getName();
        String lockValue = getLockValue(lock);

        // 执行Lua脚本查询剩余时间
        Long remainingTime = redisTemplate.execute(
                checkLockStatusScript,
                Collections.singletonList(lockKey),
                lockValue
        );
        return remainingTime != null ? remainingTime : -1;
    }

    /**
     * 场景7：默认参数获取锁（非阻塞，等待3秒，自动续期）
     */
    public RLock tryLockDefault(String businessKey) {
        return tryLock(businessKey, 3, -1, TimeUnit.SECONDS);
    }

    /**
     * 场景8：带重试的获取锁（适用于高并发场景）
     * @param businessKey 业务键
     * @param waitTime 每次获取锁的最大等待时长
     * @param leaseTime 锁持有时间
     * @param unit 时间单位
     * @param retryCount 重试次数
     * @param retryIntervalMs 重试间隔（毫秒）
     * @return 锁对象（获取失败返回null）
     */
    public RLock tryLockWithRetry(String businessKey, long waitTime, long leaseTime, TimeUnit unit, int retryCount, long retryIntervalMs) {
        RLock lock = null;
        for (int i = 0; i < retryCount; i++) {
            try {
                lock = tryLock(businessKey, waitTime, leaseTime, unit);
                if (lock != null) {
                    return lock;
                }
                // 等待后重试
                Thread.sleep(retryIntervalMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        return null;
    }

    /**
     * 场景9：带重试的获取锁（默认参数：重试5次，每次等待200ms）
     * @param businessKey 业务键
     * @return 锁对象（获取失败返回null）
     */
    public RLock tryLockWithRetry(String businessKey) {
        return tryLockWithRetry(businessKey, 5, 60, TimeUnit.SECONDS, 5, 200);
    }

    /**
     * 使用Redis原子递增数值（无需获取锁，适合高并发场景）
     * @param key Redis键
     * @param delta 增量（正数增加，负数减少）
     * @return 递增后的值
     */
    public Long increment(String key, long delta) {
        return redisTemplate.opsForValue().increment(key, delta);
    }

    /**
     * 使用Redis原子递增数值（带初始化）
     * @param key Redis键
     * @param delta 增量
     * @param initialValue 初始值（key不存在时设置）
     * @return 递增后的值
     */
    public Long incrementWithInit(String key, long delta, long initialValue) {
        Boolean exists = redisTemplate.hasKey(key);
        if (exists == null || !exists) {
            redisTemplate.opsForValue().setIfAbsent(key, initialValue);
        }
        return redisTemplate.opsForValue().increment(key, delta);
    }

    /**
     * 获取Redis中的值
     */
    public Object get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    /**
     * 设置Redis中的值
     */
    public void set(String key, Object value) {
        redisTemplate.opsForValue().set(key, value);
    }

    /**
     * 设置Redis中的值（带过期时间）
     */
    public void set(String key, Object value, long timeout, TimeUnit unit) {
        redisTemplate.opsForValue().set(key, value, timeout, unit);
    }

    /**
     * 删除Redis中的值
     */
    public Boolean delete(String key) {
        return redisTemplate.delete(key);
    }

    // ==================== 辅助方法 ====================

    /**
     * 生成完整锁键
     */
    private String getFullLockKey(String businessKey) {
        return LOCK_KEY_PREFIX + businessKey;
    }

    /**
     * 获取Redisson锁的内部值（用于Lua脚本校验）
     * Redisson锁值格式：{"uuid":"xxx","threadId":123}
     */
    private String getLockValue(RLock lock) {
        // 通过反射获取Redisson锁的内部值（实际项目中可缓存或通过Redisson API获取）
        try {
            // Redisson的RLock实现类为RedissonLock，其内部有getLockName()方法返回完整键，
            // 锁值存储在Redis中，可通过redisTemplate.get(lockKey)获取
            return (String) redisTemplate.opsForValue().get(lock.getName());
        } catch (Exception e) {
            throw new RuntimeException("获取锁值失败", e);
        }
    }
}
