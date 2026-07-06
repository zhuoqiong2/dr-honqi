package com.dr.driver.common.common.util;

import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.common.common.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 接口限流工具类（基于 Redis 实现）
 * 支持：IP限流、用户ID限流、接口全局限流
 */
@Slf4j
@Component
public class RateLimiterUtil {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * 检查是否允许请求（超过限制则抛出异常）
     * @param key 限流标识（如：ip:127.0.0.1 或 user:1001 或 api:/app/auth/login）
     * @param maxCount 单位时间内最大请求数
     * @param period 时间周期（秒）
     */
    public void check(String key, int maxCount, int period) {
        if (!tryAcquire(key, maxCount, period)) {
            log.warn("接口限流：key={}, 超过{}秒内{}次的限制", key, period, maxCount);
            throw new BusinessException(ResultCodeEnum.SYSTEM_BUSY.getCode(), "请求过于频繁，请稍后再试");
        }
    }

    /**
     * 尝试获取请求许可（返回是否允许）
     * @param key 限流标识
     * @param maxCount 单位时间内最大请求数
     * @param period 时间周期（秒）
     * @return 是否允许请求
     */
    public boolean tryAcquire(String key, int maxCount, int period) {
        try {
            // 1. 生成 Redis 键（格式：rate_limit:{key}）
            String redisKey = "rate_limit:" + key;

            // 2. 使用 Redis 自增计数器（原子操作，确保线程安全）
            Long count = redisTemplate.opsForValue().increment(redisKey, 1);

            // 3. 首次计数：设置过期时间（避免永久存储）
            if (count != null && count == 1) {
                redisTemplate.expire(redisKey, period, TimeUnit.SECONDS);
            }

            // 4. 判断是否超过限制（count 可能为 null，默认拒绝）
            return count != null && count <= maxCount;
        } catch (Exception e) {
            // Redis连接失败时，降级为允许请求
            log.warn("Redis连接失败，限流降级为允许请求: {}", e.getMessage());
            return true;
        }
    }

    // ============================ 快捷限流方法 ============================

    /**
     * IP 限流（限制单个IP的请求频率）
     * @param ip IP地址
     * @param maxCount 单位时间内最大请求数
     * @param period 时间周期（秒）
     */
    public void checkByIp(String ip, int maxCount, int period) {
        check("ip:" + ip, maxCount, period);
    }

    /**
     * 用户 ID 限流（限制单个用户的请求频率）
     * @param userId 用户ID
     * @param maxCount 单位时间内最大请求数
     * @param period 时间周期（秒）
     */
    public void checkByUserId(Long userId, int maxCount, int period) {
        check("user:" + userId, maxCount, period);
    }

    /**
     * 接口全局限流（限制整个接口的请求频率）
     * @param apiPath 接口路径（如：/app/auth/login）
     * @param maxCount 单位时间内最大请求数
     * @param period 时间周期（秒）
     */
    public void checkByApi(String apiPath, int maxCount, int period) {
        check("api:" + apiPath, maxCount, period);
    }
}