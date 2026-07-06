package com.dr.driver.common.clients.iots.util;

import cn.hutool.core.util.StrUtil;
import com.dr.driver.common.common.constant.ApiConstant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 缓存工具类（高性能核心）
 * 本地缓存+Redis分布式缓存，热点数据快速命中
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CacheUtil {
    private final StringRedisTemplate redisTemplate;

    // 存入缓存
    public void set(String key, String value, long expireSeconds) {
        redisTemplate.opsForValue().set(key, value, expireSeconds, TimeUnit.SECONDS);
    }

    // 获取缓存
    public String get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    // 删除缓存
    public void del(String key) {
        redisTemplate.delete(key);
    }

    // 缓存是否存在
    public boolean exists(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    // 存入令牌缓存
    public void setToken(String token, String value) {
        set(ApiConstant.CACHE_PREFIX_TOKEN + token, value, ApiConstant.CACHE_TOKEN_EXPIRE);
    }

    // 获取令牌缓存
    public String getToken(String token) {
        return get(ApiConstant.CACHE_PREFIX_TOKEN + token);
    }

    // 缓存非空判断
    public boolean isNotEmpty(String value) {
        return StrUtil.isNotBlank(value);
    }
}
