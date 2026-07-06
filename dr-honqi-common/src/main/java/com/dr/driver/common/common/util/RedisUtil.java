package com.dr.driver.common.common.util;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.*;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Redis 工具类（基于 Spring Data Redis 封装）
 */
@Component
public class RedisUtil {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    // ============================ 通用操作 ============================

    /**
     * 删除键
     * @param key 键
     * @return 是否删除成功
     */
    public boolean delete(String key) {
        return Boolean.TRUE.equals(redisTemplate.delete(key));
    }

    /**
     * 批量删除键
     * @param keys 键集合
     * @return 删除的数量
     */
    public Long delete(Collection<String> keys) {
        return redisTemplate.delete(keys);
    }

    /**
     * 检查键是否存在
     * @param key 键
     * @return 是否存在
     */
    public boolean hasKey(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    /**
     * 设置键的过期时间
     * @param key 键
     * @param timeout 过期时间
     * @param unit 时间单位
     * @return 是否设置成功
     */
    public boolean expire(String key, long timeout, TimeUnit unit) {
        return Boolean.TRUE.equals(redisTemplate.expire(key, timeout, unit));
    }

    /**
     * 获取键的过期时间
     * @param key 键
     * @param unit 时间单位
     * @return 过期时间（-1：永不过期；-2：键不存在）
     */
    public Long getExpire(String key, TimeUnit unit) {
        return redisTemplate.getExpire(key, unit);
    }

    /**
     * 移除键的过期时间（设置为永不过期）
     * @param key 键
     * @return 是否设置成功
     */
    public boolean persist(String key) {
        return Boolean.TRUE.equals(redisTemplate.persist(key));
    }


    // ============================ 字符串操作 ============================

    /**
     * 设置字符串值
     * @param key 键
     * @param value 值
     */
    public void set(String key, Object value) {
        redisTemplate.opsForValue().set(key, value);
    }

    /**
     * 设置字符串值并指定过期时间
     * @param key 键
     * @param value 值
     * @param timeout 过期时间
     * @param unit 时间单位
     */
    public void set(String key, Object value, long timeout, TimeUnit unit) {
        redisTemplate.opsForValue().set(key, value, timeout, unit);
    }

    /**
     * 只有键不存在时才设置值
     * @param key 键
     * @param value 值
     * @return 是否设置成功
     */
    public boolean setIfAbsent(String key, Object value) {
        return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(key, value));
    }

    /**
     * 只有键不存在时才设置值并指定过期时间
     * @param key 键
     * @param value 值
     * @param timeout 过期时间
     * @param unit 时间单位
     * @return 是否设置成功
     */
    public boolean setIfAbsent(String key, Object value, long timeout, TimeUnit unit) {
        return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(key, value, timeout, unit));
    }

    /**
     * 获取字符串值
     * @param key 键
     * @return 值（不存在则返回 null）
     */
    public Object get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    /**
     * 自增（适用于计数器）
     * @param key 键
     * @param delta 增量（正数自增，负数自减）
     * @return 自增后的值
     */
    public Long increment(String key, long delta) {
        return redisTemplate.opsForValue().increment(key, delta);
    }

    /**
     * 自增浮点数
     * @param key 键
     * @param delta 增量
     * @return 自增后的值
     */
    public Double increment(String key, double delta) {
        return redisTemplate.opsForValue().increment(key, delta);
    }


    // ============================ 哈希操作 ============================

    /**
     * 向哈希表中放入一个键值对
     * @param key 哈希表键
     * @param hashKey 哈希表中的字段
     * @param value 字段值
     * @return 是否成功
     */
    public boolean hSet(String key, String hashKey, Object value) {
        redisTemplate.opsForHash().put(key, hashKey, value);
        return true;
    }

    /**
     * 向哈希表中放入一个键值对并设置过期时间
     * @param key 哈希表键
     * @param hashKey 哈希表中的字段
     * @param value 字段值
     * @param timeout 过期时间
     * @param unit 时间单位
     * @return 是否成功
     */
    public boolean hSet(String key, String hashKey, Object value, long timeout, TimeUnit unit) {
        hSet(key, hashKey, value);
        return expire(key, timeout, unit);
    }

    /**
     * 获取哈希表中指定字段的值
     * @param key 哈希表键
     * @param hashKey 哈希表中的字段
     * @return 字段值
     */
    public Object hGet(String key, String hashKey) {
        return redisTemplate.opsForHash().get(key, hashKey);
    }

    /**
     * 获取哈希表中所有键值对
     * @param key 哈希表键
     * @return 键值对集合
     */
    public Map<Object, Object> hGetAll(String key) {
        return redisTemplate.opsForHash().entries(key);
    }

    /**
     * 批量向哈希表中放入键值对
     * @param key 哈希表键
     * @param map 键值对集合
     */
    public void hSetAll(String key, Map<String, Object> map) {
        redisTemplate.opsForHash().putAll(key, map);
    }

    /**
     * 删除哈希表中的指定字段
     * @param key 哈希表键
     * @param hashKeys 字段数组
     * @return 删除的数量
     */
    public Long hDelete(String key, Object... hashKeys) {
        return redisTemplate.opsForHash().delete(key, hashKeys);
    }

    /**
     * 检查哈希表中是否存在指定字段
     * @param key 哈希表键
     * @param hashKey 字段
     * @return 是否存在
     */
    public boolean hHasKey(String key, String hashKey) {
        return redisTemplate.opsForHash().hasKey(key, hashKey);
    }

    /**
     * 哈希表字段自增
     * @param key 哈希表键
     * @param hashKey 字段
     * @param delta 增量
     * @return 自增后的值
     */
    public Long hIncrement(String key, String hashKey, long delta) {
        return redisTemplate.opsForHash().increment(key, hashKey, delta);
    }


    // ============================ 列表操作 ============================

    /**
     * 向列表左侧插入元素
     * @param key 键
     * @param value 元素
     * @return 列表长度
     */
    public Long lPush(String key, Object value) {
        return redisTemplate.opsForList().leftPush(key, value);
    }

    /**
     * 向列表右侧插入元素
     * @param key 键
     * @param value 元素
     * @return 列表长度
     */
    public Long rPush(String key, Object value) {
        return redisTemplate.opsForList().rightPush(key, value);
    }

    /**
     * 从列表左侧弹出元素
     * @param key 键
     * @return 弹出的元素
     */
    public Object lPop(String key) {
        return redisTemplate.opsForList().leftPop(key);
    }

    /**
     * 从列表右侧弹出元素
     * @param key 键
     * @return 弹出的元素
     */
    public Object rPop(String key) {
        return redisTemplate.opsForList().rightPop(key);
    }

    /**
     * 获取列表指定范围的元素
     * @param key 键
     * @param start 开始索引（0为第一个元素）
     * @param end 结束索引（-1为最后一个元素）
     * @return 元素列表
     */
    public List<Object> lRange(String key, long start, long end) {
        return redisTemplate.opsForList().range(key, start, end);
    }

    /**
     * 获取列表长度
     * @param key 键
     * @return 长度
     */
    public Long lSize(String key) {
        return redisTemplate.opsForList().size(key);
    }


    // ============================ 集合操作 ============================

    /**
     * 向集合中添加元素
     * @param key 键
     * @param values 元素数组
     * @return 添加的元素数量
     */
    public Long sAdd(String key, Object... values) {
        return redisTemplate.opsForSet().add(key, values);
    }

    /**
     * 获取集合中的所有元素
     * @param key 键
     * @return 元素集合
     */
    public Set<Object> sMembers(String key) {
        return redisTemplate.opsForSet().members(key);
    }

    /**
     * 检查元素是否在集合中
     * @param key 键
     * @param value 元素
     * @return 是否存在
     */
    public boolean sIsMember(String key, Object value) {
        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(key, value));
    }

    /**
     * 从集合中删除元素
     * @param key 键
     * @param values 元素数组
     * @return 删除的元素数量
     */
    public Long sRemove(String key, Object... values) {
        return redisTemplate.opsForSet().remove(key, values);
    }

    /**
     * 获取集合大小
     * @param key 键
     * @return 大小
     */
    public Long sSize(String key) {
        return redisTemplate.opsForSet().size(key);
    }


    // ============================ 有序集合操作（ZSet） ============================

    /**
     * 向有序集合中添加元素（带分数）
     * @param key 键
     * @param value 元素
     * @param score 分数
     * @return 是否添加成功
     */
    public boolean zAdd(String key, Object value, double score) {
        return Boolean.TRUE.equals(redisTemplate.opsForZSet().add(key, value, score));
    }

    /**
     * 获取有序集合中元素的分数
     * @param key 键
     * @param value 元素
     * @return 分数（不存在则返回 null）
     */
    public Double zScore(String key, Object value) {
        return redisTemplate.opsForZSet().score(key, value);
    }

    /**
     * 获取有序集合中指定分数范围的元素（升序）
     * @param key 键
     * @param min 最小分数
     * @param max 最大分数
     * @return 元素集合
     */
    public Set<Object> zRangeByScore(String key, double min, double max) {
        return redisTemplate.opsForZSet().rangeByScore(key, min, max);
    }

    /**
     * 从有序集合中删除元素
     * @param key 键
     * @param values 元素数组
     * @return 删除的元素数量
     */
    public Long zRemove(String key, Object... values) {
        return redisTemplate.opsForZSet().remove(key, values);
    }

    /**
     * 获取有序集合的大小
     * @param key 键
     * @return 大小
     */
    public Long zSize(String key) {
        return redisTemplate.opsForZSet().size(key);
    }
}