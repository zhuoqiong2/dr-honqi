package com.dr.driver.service.service.impl;

import com.dr.driver.common.common.constant.SysDictCodeConstant;
import com.dr.driver.common.common.util.RedissonLuaDistributedLockUtil;
import com.dr.driver.service.entity.DriverFreeKwhCoupon;
import com.dr.driver.service.entity.DriverLevelConfig;
import com.dr.driver.service.entity.DriverRwbCalcRuleConfig;
import com.dr.driver.service.entity.DriverRwbExchangeRecord;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.service.DriverFreeKwhCouponService;
import com.dr.driver.service.service.DriverLevelConfigService;
import com.dr.driver.service.service.DriverRwbCalcRuleConfigService;
import com.dr.driver.service.service.DriverRwbExchangeRecordService;
import com.dr.driver.service.service.DriverRwbExchangeService;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.SysDictService;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.redisson.api.RLock;

/**
 * RWB兑换优惠券服务实现类
 * 每天凌晨执行，将司机账户中的RWB按照配置的比例兑换为电量优惠券
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverRwbExchangeServiceImpl implements DriverRwbExchangeService {

    private final DriverUserService driverUserService;
    private final DriverRwbCalcRuleConfigService rwbCalcRuleConfigService;
    private final DriverLevelConfigService levelConfigService;
    private final DriverFreeKwhCouponService freeKwhCouponService;
    private final DriverRwbExchangeRecordService rwbExchangeRecordService;
    private final RedissonLuaDistributedLockUtil redissonLockUtil;
    private final SysDictService sysDictService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> exchangeRwbToCoupon() {
        Map<String, Object> result = new HashMap<>();
        log.info("开始执行RWB兑换优惠券任务");

        // 获取分布式锁
        String lockKey = "rwb:exchange:coupon:daily";
        RLock lock = null;
        try {
            lock = redissonLockUtil.tryLock(lockKey, 5, 60, TimeUnit.SECONDS);
            if (lock == null) {
                result.put("success", false);
                result.put("message", "系统繁忙，请稍后重试");
                return result;
            }

            // 获取RWB兑换门槛配置（必须配置，否则无法执行）
            DriverRwbCalcRuleConfig ruleConfig = getExchangeConfig();
            if (ruleConfig == null || ruleConfig.getRwbExchangeMin() == null) {
                result.put("success", false);
                result.put("message", "请先配置RWB兑换规则");
                return result;
            }
            Integer exchangeMin = ruleConfig.getRwbExchangeMin();

            // 获取默认汇率和优惠券有效期（从字典表）
            BigDecimal defaultExchangeRate = sysDictService.getDictValueBigDecimal(
                    SysDictCodeConstant.RWB_EXCHANGE_KWH, new BigDecimal("10.00"));
            int expireHours = sysDictService.getDictValueInt(SysDictCodeConstant.RWB_EXCHANGE_EXPIRE_HOURS, 720);

            log.info("RWB兑换配置：门槛={} RWB, 默认汇率={}, 过期小时={}", exchangeMin, defaultExchangeRate, expireHours);

            // 查询所有状态正常的司机
            List<DriverUser> allDrivers = driverUserService.lambdaQuery()
                    .eq(DriverUser::getAccountStatus, 1)
                    .isNotNull(DriverUser::getRwbBalance)
                    .gt(DriverUser::getRwbBalance, 0)
                    .list();

            if (allDrivers.isEmpty()) {
                result.put("success", true);
                result.put("totalDrivers", 0);
                result.put("successCount", 0);
                result.put("failCount", 0);
                result.put("skipCount", 0);
                result.put("totalRwbExchanged", BigDecimal.ZERO);
                result.put("totalKwhGenerated", BigDecimal.ZERO);
                result.put("message", "无满足条件的司机");
                return result;
            }

            // 批量获取等级配置
            List<Integer> levels = allDrivers.stream()
                    .map(DriverUser::getLevel)
                    .filter(l -> l != null)
                    .distinct()
                    .collect(Collectors.toList());
            Map<Integer, BigDecimal> levelExchangeRateMap = new HashMap<>();
            for (Integer level : levels) {
                DriverLevelConfig config = levelConfigService.getByLevel(level);
                if (config != null && config.getExchangeRate() != null) {
                    levelExchangeRateMap.put(level, config.getExchangeRate());
                }
            }

            int totalDrivers = allDrivers.size();
            int successCount = 0;
            int failCount = 0;
            int skipCount = 0;
            BigDecimal totalRwbExchanged = BigDecimal.ZERO;
            BigDecimal totalKwhGenerated = BigDecimal.ZERO;
            List<DriverFreeKwhCoupon> couponsToSave = new ArrayList<>();
            List<DriverRwbExchangeRecord> recordsToSave = new ArrayList<>();
            List<LambdaUpdateWrapper<DriverUser>> updateWrappers = new ArrayList<>();

            LocalDate yesterday = LocalDate.now().minusDays(1);
            String couponDate = yesterday.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

            for (DriverUser driver : allDrivers) {
                try {
                    Long driverId = driver.getId();
                    Integer driverLevel = driver.getLevel();
                    BigDecimal rwbBalance = driver.getRwbBalance();

                    // 检查RWB余额是否超过门槛
                    if (rwbBalance == null || rwbBalance.compareTo(new BigDecimal(exchangeMin)) < 0) {
                        skipCount++;
                        log.debug("司机 {} RWB余额 {} 低于门槛 {}，跳过", driverId, rwbBalance, exchangeMin);
                        continue;
                    }

                    // 获取该等级的兑换汇率 (RWB/度)
                    BigDecimal exchangeRate = levelExchangeRateMap.getOrDefault(driverLevel, defaultExchangeRate);

                    // 计算可兑换的kWh = RWB余额 / 汇率
                    // 例如: 100 RWB / 10.00 (汇率) = 10 kWh
                    BigDecimal exchangeKwh = rwbBalance.divide(exchangeRate, 2, RoundingMode.HALF_UP);

                    // 累计已使用RWB
                    BigDecimal rwbUsedBalance = driver.getRwbUsedBalance();
                    if (rwbUsedBalance == null) {
                        rwbUsedBalance = BigDecimal.ZERO;
                    }
                    BigDecimal newRwbUsedBalance = rwbUsedBalance.add(rwbBalance);

                    // 创建优惠券
                    DriverFreeKwhCoupon coupon = new DriverFreeKwhCoupon();
                    coupon.setDriverId(driverId);
                    coupon.setKwhAmount(exchangeKwh);
                    coupon.setExpireTime(LocalDateTime.now().plusHours(expireHours));
                    coupon.setStatus(0);
                    coupon.setCouponDate(couponDate);
                    coupon.setCreateTime(LocalDateTime.now());
                    coupon.setUpdateTime(LocalDateTime.now());
                    couponsToSave.add(coupon);

                    // 创建兑换记录
                    DriverRwbExchangeRecord exchangeRecord = new DriverRwbExchangeRecord();
                    exchangeRecord.setDriverId(driverId);
                    exchangeRecord.setExchangeRwbAmount(rwbBalance);
                    exchangeRecord.setExchangeKwhAmount(exchangeKwh);
                    exchangeRecord.setExchangeRate(exchangeRate);
                    exchangeRecord.setExchangeMonth(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMM")));
                    recordsToSave.add(exchangeRecord);

                    // 更新司机RWB余额
                    LambdaUpdateWrapper<DriverUser> updateWrapper = new LambdaUpdateWrapper<>();
                    updateWrapper.eq(DriverUser::getId, driverId)
                            .set(DriverUser::getRwbBalance, BigDecimal.ZERO)
                            .set(DriverUser::getRwbUsedBalance, newRwbUsedBalance);
                    updateWrappers.add(updateWrapper);

                    successCount++;
                    totalRwbExchanged = totalRwbExchanged.add(rwbBalance);
                    totalKwhGenerated = totalKwhGenerated.add(exchangeKwh);

                    log.info("司机 {} RWB兑换优惠券成功，消耗RWB: {}, 获得电量: {}度",
                            driverId, rwbBalance, exchangeKwh);

                } catch (Exception e) {
                    failCount++;
                    log.error("司机 {} RWB兑换优惠券失败: {}", driver.getId(), e.getMessage(), e);
                }
            }

            // 批量保存
            if (!couponsToSave.isEmpty()) {
                freeKwhCouponService.saveBatch(couponsToSave);
            }
            if (!recordsToSave.isEmpty()) {
                rwbExchangeRecordService.saveBatch(recordsToSave);
            }
            for (LambdaUpdateWrapper<DriverUser> wrapper : updateWrappers) {
                driverUserService.update(wrapper);
            }

            log.info("RWB兑换优惠券任务完成，总司机数: {}, 成功: {}, 失败: {}, 跳过: {}, 兑换RWB: {}, 生成电量: {}",
                    totalDrivers, successCount, failCount, skipCount, totalRwbExchanged, totalKwhGenerated);

            result.put("success", true);
            result.put("totalDrivers", totalDrivers);
            result.put("successCount", successCount);
            result.put("failCount", failCount);
            result.put("skipCount", skipCount);
            result.put("totalRwbExchanged", totalRwbExchanged);
            result.put("totalKwhGenerated", totalKwhGenerated);
            result.put("message", "任务执行完成");

            return result;

        } catch (Exception e) {
            log.error("RWB兑换优惠券任务异常: {}", e.getMessage(), e);
            result.put("success", false);
            result.put("message", "系统异常: " + e.getMessage());
            return result;
        } finally {
            if (lock != null && lock.isHeldByCurrentThread()) {
                redissonLockUtil.unlock(lock);
            }
        }
    }

    /**
     * 获取RWB兑换配置
     */
    private DriverRwbCalcRuleConfig getExchangeConfig() {
        try {
            return rwbCalcRuleConfigService.getActiveRule();
        } catch (Exception e) {
            log.warn("获取RWB兑换配置失败，使用默认配置: {}", e.getMessage());
            return null;
        }
    }

}
