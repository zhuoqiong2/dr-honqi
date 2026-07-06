package com.dr.driver.service.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.clients.charginghub.model.request.ChargingHubCouponGenerateRequest;
import com.dr.driver.common.clients.charginghub.model.response.ChargingHubCouponDetailResponse;
import com.dr.driver.common.clients.charginghub.strategy.ChargingHubCouponGenerateStrategy;
import com.dr.driver.common.common.constant.RedissonDistributedConstant;
import com.dr.driver.common.common.constant.SysDictCodeConstant;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.common.common.enums.RwbTransactionTypeEnum;
import com.dr.driver.common.common.util.RedissonLuaDistributedLockUtil;
import com.dr.driver.service.entity.DriverFreeKwhCoupon;
import com.dr.driver.service.entity.DriverLevelConfig;
import com.dr.driver.service.entity.DriverRwbExchangeRecord;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.mapper.DriverFreeKwhCouponMapper;
import com.dr.driver.service.service.DriverFreeKwhCouponService;
import com.dr.driver.service.service.DriverLevelConfigService;
import com.dr.driver.service.service.DriverRwbExchangeRecordService;
import com.dr.driver.service.service.DriverRwbSummaryService;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.SysDictService;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.redisson.api.RLock;

/**
 * 司机免费换电优惠券表 服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverFreeKwhCouponServiceImpl extends ServiceImpl<DriverFreeKwhCouponMapper, DriverFreeKwhCoupon> implements DriverFreeKwhCouponService {

    private final DriverFreeKwhCouponMapper driverFreeKwhCouponMapper;
    private final DriverUserService driverUserService;
    private final DriverLevelConfigService levelConfigService;
    private final DriverRwbExchangeRecordService rwbExchangeRecordService;
    private final DriverRwbSummaryService driverRwbSummaryService;
    private final RedissonLuaDistributedLockUtil redissonLockUtil;
    private final SysDictService sysDictService;
    private final ChargingHubCouponGenerateStrategy couponGenerateStrategy;

    @Override
    public List<DriverFreeKwhCoupon> getCouponsByDriverId(Long driverId) {
        try {
            return this.lambdaQuery()
                    .eq(DriverFreeKwhCoupon::getDriverId, driverId)
                    .orderByDesc(DriverFreeKwhCoupon::getCreateTime)
                    .list();
        } catch (Exception e) {
            log.error("根据司机ID查询优惠券失败，司机ID: {}, 错误: {}", driverId, e.getMessage(), e);
            return null;
        }
    }

    @Override
    public List<DriverFreeKwhCoupon> getCouponsByDriverIdAndType(Long driverId, Integer type) {
        try {
            if (ObjectUtil.isEmpty(type)){
                type = 0;
            }
            LocalDateTime now = LocalDateTime.now();
            if (type == null) {
                // 不区分类型，返回所有
                return this.lambdaQuery()
                        .eq(DriverFreeKwhCoupon::getDriverId, driverId)
                        .orderByDesc(DriverFreeKwhCoupon::getCreateTime)
                        .list();
            } else if (type == 0) {
                // 未使用: status=0 且未过期
                return this.lambdaQuery()
                        .eq(DriverFreeKwhCoupon::getDriverId, driverId)
                        .eq(DriverFreeKwhCoupon::getStatus, 0)
                        .gt(DriverFreeKwhCoupon::getExpireTime, now)
                        .orderByDesc(DriverFreeKwhCoupon::getCreateTime)
                        .list();
            } else if (type == 1) {
                // 已使用: status=1
                return this.lambdaQuery()
                        .eq(DriverFreeKwhCoupon::getDriverId, driverId)
                        .eq(DriverFreeKwhCoupon::getStatus, 1)
                        .orderByDesc(DriverFreeKwhCoupon::getCreateTime)
                        .list();
            } else if (type == 2) {
                // 已过期: status=0 且已过期（通过过期时间判断）
                return this.lambdaQuery()
                        .eq(DriverFreeKwhCoupon::getDriverId, driverId)
                        .eq(DriverFreeKwhCoupon::getStatus, 0)
                        .le(DriverFreeKwhCoupon::getExpireTime, now)
                        .orderByDesc(DriverFreeKwhCoupon::getCreateTime)
                        .list();
            } else {
                // 未知类型，返回所有
                return this.lambdaQuery()
                        .eq(DriverFreeKwhCoupon::getDriverId, driverId)
                        .orderByDesc(DriverFreeKwhCoupon::getCreateTime)
                        .list();
            }
        } catch (Exception e) {
            log.error("根据司机ID和类型查询优惠券失败，司机ID: {}, 类型: {}, 错误: {}", driverId, type, e.getMessage(), e);
            return null;
        }
    }

    @Override
    public boolean batchCreateCoupons(List<DriverFreeKwhCoupon> coupons) {
        try {
            return this.saveBatch(coupons);
        } catch (Exception e) {
            log.error("批量创建优惠券失败，错误: {}", e.getMessage(), e);
            return false;
        }
    }

    @Override
    public boolean updateCouponStatus(Long id, Integer status) {
        try {
            DriverFreeKwhCoupon coupon = new DriverFreeKwhCoupon();
            coupon.setId(id);
            coupon.setStatus(status);
            return this.updateById(coupon);
        } catch (Exception e) {
            log.error("更新优惠券状态失败，优惠券ID: {}, 状态: {}, 错误: {}", id, status, e.getMessage(), e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> exchangeRwb(Long driverId) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);

        // 获取字典表中配置的每日兑换电量度数（默认10度）
        BigDecimal exchangeKwh = sysDictService.getDictValueBigDecimal(SysDictCodeConstant.RWB_EXCHANGE_KWH, BigDecimal.TEN);
        // 获取字典表中配置的每日兑换次数限制（默认1次）
        int dailyExchangeLimit = sysDictService.getDictValueInt(SysDictCodeConstant.RWB_EXCHANGE_DAILY_LIMIT, 1);
        // 获取字典表中配置的优惠券过期时间（默认720小时=30天）
        int expireHours = sysDictService.getDictValueInt(SysDictCodeConstant.RWB_EXCHANGE_EXPIRE_HOURS, 12);

        // 获取分布式锁，使用常量定义的锁key
        String lockKey = String.format(RedissonDistributedConstant.DRIVER_RWB_EXCHANGE_LOCK_KEY, driverId);
        RLock lock = null;
        try {
            lock = redissonLockUtil.tryLock(lockKey, 5, 30, TimeUnit.SECONDS);
            if (lock == null) {
                result.put("message", "系统繁忙，请稍后重试");
                return result;
            }

            DriverUser driverUser = driverUserService.getById(driverId);
            if (driverUser == null) {
                result.put("message", "用户不存在");
                return result;
            }

            // 检查今日兑换次数是否达到限制
            String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            int todayExchangeCount = rwbExchangeRecordService.getTodayExchangeCount(driverId, today);
            if (todayExchangeCount >= dailyExchangeLimit) {
                result.put("message", "今日兑换次数已达上限，每人每天最多兑换" + dailyExchangeLimit + "次");
                return result;
            }

            // 获取当前等级配置
            Integer currentLevel = driverUser.getLevel();
            if (currentLevel == null) {
                result.put("message", "用户等级信息异常");
                return result;
            }

            DriverLevelConfig levelConfig = levelConfigService.getByLevel(currentLevel);
            if (levelConfig == null) {
                result.put("message", "等级配置不存在");
                return result;
            }

            // 检查当月兑换是否达到上限
            String currentMonth = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
            BigDecimal monthlyUsedRwb = rwbExchangeRecordService.getMonthlyUsedRwb(driverId, currentMonth);
            if (monthlyUsedRwb == null) {
                monthlyUsedRwb = BigDecimal.ZERO;
            }

            Integer monthlyExchangeLimit = levelConfig.getMonthlyExchangeLimit();
            if (monthlyExchangeLimit == null) {
                monthlyExchangeLimit = 0;
            }

            // 计算当月剩余可用RWB
            BigDecimal monthlyRemainingRwb = BigDecimal.valueOf(monthlyExchangeLimit).subtract(monthlyUsedRwb);
            if (monthlyRemainingRwb.compareTo(BigDecimal.ZERO) <= 0) {
                result.put("message", "本月RWB兑换已达上限");
                return result;
            }

            // 计算兑换所需的RWB数量 = 电量度数 * 汇率
            BigDecimal exchangeRate = levelConfig.getExchangeRate();
            if (exchangeRate == null || exchangeRate.compareTo(BigDecimal.ZERO) <= 0) {
                result.put("message", "兑换汇率配置异常");
                return result;
            }

            BigDecimal requiredRwb = exchangeKwh.multiply(exchangeRate);

            // 检查RWB余额是否足够
            BigDecimal rwbBalance = driverUser.getRwbBalance();
            if (rwbBalance == null || rwbBalance.compareTo(requiredRwb) < 0) {
                result.put("message", "RWB余额不足，需要" + requiredRwb.intValue() + "RWB");
                return result;
            }

            // 限制兑换RWB不能超过当月剩余额度
            if (requiredRwb.compareTo(monthlyRemainingRwb) > 0) {
                result.put("message", "单次兑换不能超过当月剩余额度" + monthlyRemainingRwb.intValue() + "RWB");
                return result;
            }

            // 使用雪花ID作为优惠券 referenceId
            Long couponRefId = IdUtil.getSnowflakeNextId();

            // 构建ChargingHub优惠券生成请求
            ChargingHubCouponGenerateRequest couponRequest = new ChargingHubCouponGenerateRequest();
            couponRequest.setClientId("DRAGONRISE");
            couponRequest.setUnit("KW");  // 千瓦时
            couponRequest.setValue(exchangeKwh.intValue());
            couponRequest.setPeriod(expireHours);
            couponRequest.setPeriodUnit("HOUR");
            // 从driver_user表获取countryCode
            String countryCodeStr = driverUser.getCountryCode();
            Integer countryCode = countryCodeStr != null ? Integer.parseInt(countryCodeStr) : 852;
            couponRequest.setCountryCode(countryCode);
            couponRequest.setPhone(driverUser.getPhone());
            couponRequest.setReferenceId(String.valueOf(couponRefId));

            // 调用ChargingHub生成优惠券
            CommonResponse<ChargingHubCouponDetailResponse> couponResp = couponGenerateStrategy.invoke(couponRequest);
            if (!couponResp.isSuccess() || couponResp.getData() == null) {
                result.put("message", "优惠券生成失败: " + couponResp.getMsg());
                return result;
            }

            // 获取ChargingHub返回的优惠券ID
            String chargingHubCouponId = couponResp.getData().getCouponId();

            // 创建本地优惠券记录
            DriverFreeKwhCoupon coupon = new DriverFreeKwhCoupon();
            coupon.setId(couponRefId);
            coupon.setCouponId(chargingHubCouponId);
            coupon.setDriverId(driverId);
            coupon.setKwhAmount(exchangeKwh);
            coupon.setStatus(0); // 未使用
            coupon.setExpireTime(LocalDateTime.now().plusHours(expireHours)); // 从字典表获取的过期时间（小时）
            coupon.setCouponDate(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))); // 优惠券日期为今天
            driverFreeKwhCouponMapper.insert(coupon);

            // 扣减RWB余额
            boolean deductResult = driverUserService.subtractionRwbToUserBalance(
                    driverId, requiredRwb, RwbTransactionTypeEnum.EXCHANGE_COUPON.getCode(), LocalDate.now().toString(), RwbTransactionTypeEnum.EXCHANGE_COUPON.getMessage());
            if (!deductResult) {
                result.put("message", "RWB扣减失败");
                return result;
            }

            // 获取更新后的余额
            DriverUser updatedUser = driverUserService.getById(driverId);
            BigDecimal newRwbBalance = updatedUser != null ? updatedUser.getRwbBalance() : BigDecimal.ZERO;

            // 创建兑换记录
            DriverRwbExchangeRecord record = new DriverRwbExchangeRecord();
            record.setDriverId(driverId);
            record.setExchangeRwbAmount(requiredRwb);
            record.setExchangeKwhAmount(exchangeKwh);
            record.setExchangeRate(exchangeRate);
            record.setExchangeMonth(currentMonth);
            rwbExchangeRecordService.createExchangeRecord(record);

            log.info("用户 {} 兑换RWB成功，消耗RWB: {}, 获得优惠券: {}度", driverId, requiredRwb, exchangeKwh);

            result.put("success", true);
            result.put("exchangeRwbAmount", requiredRwb);
            result.put("exchangeKwhAmount", exchangeKwh);
            result.put("couponId", chargingHubCouponId);
            result.put("rwbBalance", newRwbBalance);
            result.put("message", "兑换成功，获得" + exchangeKwh.intValue() + "度电量优惠券");

            return result;
        } catch (Exception e) {
            log.error("RWB兑换异常，driverId: {}", driverId, e);
            result.put("message", "系统异常: " + e.getMessage());
            return result;
        } finally {
            if (lock != null && lock.isHeldByCurrentThread()) {
                redissonLockUtil.unlock(lock);
            }
        }
    }

    @Override
    public Integer getTodayAvailableCouponCount(Long driverId) {
        try {
            LocalDateTime now = LocalDateTime.now();
            // 今日可用：status=0 且未过期
            Long count = this.lambdaQuery()
                    .eq(DriverFreeKwhCoupon::getDriverId, driverId)
                    .eq(DriverFreeKwhCoupon::getStatus, 0)
                    .gt(DriverFreeKwhCoupon::getExpireTime, now)
                    .count();
            return count != null ? count.intValue() : 0;
        } catch (Exception e) {
            log.error("获取今日可用优惠券数量失败，driverId: {}", driverId, e);
            return 0;
        }
    }

    @Override
    public Integer getMonthlyUsedCouponCount(Long driverId) {
        try {
            // 获取本月的第一天
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime monthStart = now.withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
            LocalDateTime monthEnd = monthStart.plusMonths(1);

            // 本月已使用：status=1 且 create_time 在本月内
            Long count = this.lambdaQuery()
                    .eq(DriverFreeKwhCoupon::getDriverId, driverId)
                    .eq(DriverFreeKwhCoupon::getStatus, 1)
                    .ge(DriverFreeKwhCoupon::getCreateTime, monthStart)
                    .lt(DriverFreeKwhCoupon::getCreateTime, monthEnd)
                    .count();
            return count != null ? count.intValue() : 0;
        } catch (Exception e) {
            log.error("获取本月已使用优惠券数量失败，driverId: {}", driverId, e);
            return 0;
        }
    }

    @Override
    public Integer getMonthlyTotalCouponCount(Long driverId) {
        try {
            // 获取本月的第一天
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime monthStart = now.withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
            LocalDateTime monthEnd = monthStart.plusMonths(1);

            // 本月累计：create_time 在本月内的所有优惠券
            Long count = this.lambdaQuery()
                    .eq(DriverFreeKwhCoupon::getDriverId, driverId)
                    .ge(DriverFreeKwhCoupon::getCreateTime, monthStart)
                    .lt(DriverFreeKwhCoupon::getCreateTime, monthEnd)
                    .count();
            return count != null ? count.intValue() : 0;
        } catch (Exception e) {
            log.error("获取本月累计优惠券数量失败，driverId: {}", driverId, e);
            return 0;
        }
    }

    @Override
    public Integer getExpiredCouponCount(Long driverId) {
        try {
            LocalDateTime now = LocalDateTime.now();
            // 已过期：status=0 且 expire_time <= now
            Long count = this.lambdaQuery()
                    .eq(DriverFreeKwhCoupon::getDriverId, driverId)
                    .eq(DriverFreeKwhCoupon::getStatus, 0)
                    .le(DriverFreeKwhCoupon::getExpireTime, now)
                    .count();
            return count != null ? count.intValue() : 0;
        } catch (Exception e) {
            log.error("获取已过期优惠券数量失败，driverId: {}", driverId, e);
            return 0;
        }
    }

    @Override
    public Map<String, Object> useCouponForKwh(Long driverId, Long couponId) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);

        if (couponId == null) {
            result.put("message", "优惠券ID不能为空");
            return result;
        }

        // 获取字典表中配置的每日换电次数限制（默认1次）
        int dailyUseCouponLimit = sysDictService.getDictValueInt(SysDictCodeConstant.RWB_USE_COUPON_DAILY_LIMIT, 1);

        // 检查今日优惠券换电次数是否达到限制
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime todayStart = now.toLocalDate().atStartOfDay();
        LocalDateTime todayEnd = now.toLocalDate().atTime(LocalTime.MAX);
        Long todayUsedCount = this.lambdaQuery()
                .eq(DriverFreeKwhCoupon::getDriverId, driverId)
                .eq(DriverFreeKwhCoupon::getStatus, 1)
                .ge(DriverFreeKwhCoupon::getUpdateTime, todayStart)
                .le(DriverFreeKwhCoupon::getUpdateTime, todayEnd)
                .count();
        if (todayUsedCount != null && todayUsedCount >= dailyUseCouponLimit) {
            result.put("message", "今日优惠券换电次数已达上限，每人每天最多换电" + dailyUseCouponLimit + "次");
            return result;
        }

        // 获取分布式锁，锁的key为 driver:coupon:use:{couponId}
        String lockKey = "driver:coupon:use:" + couponId;
        RLock lock = null;
        try {
            lock = redissonLockUtil.tryLock(lockKey, 5, 30, TimeUnit.SECONDS);
            if (lock == null) {
                result.put("message", "系统繁忙，请稍后重试");
                return result;
            }

            // 查询优惠券
            DriverFreeKwhCoupon coupon = this.getById(couponId);
            if (coupon == null) {
                result.put("message", "优惠券不存在");
                return result;
            }

            // 检查优惠券是否属于该司机
            if (!coupon.getDriverId().equals(driverId)) {
                result.put("message", "优惠券不属于该用户");
                return result;
            }

            // 检查优惠券状态
            if (coupon.getStatus() == null || coupon.getStatus() != 0) {
                result.put("message", "优惠券状态异常或已使用");
                return result;
            }

            // 检查优惠券是否过期
            if (coupon.getExpireTime() == null || coupon.getExpireTime().isBefore(now)) {
                result.put("message", "优惠券已过期");
                return result;
            }

            // 获取优惠券的电量度数
            BigDecimal kwhAmount = coupon.getKwhAmount();
            if (kwhAmount == null || kwhAmount.compareTo(BigDecimal.ZERO) <= 0) {
                result.put("message", "优惠券电量度数异常");
                return result;
            }

            // 获取用户信息
            DriverUser driverUser = driverUserService.getById(driverId);
            if (driverUser == null) {
                result.put("message", "用户不存在");
                return result;
            }

            // 累计可使用电量
            BigDecimal availableKwh = driverUser.getAvailableKwh();
            if (availableKwh == null) {
                availableKwh = BigDecimal.ZERO;
            }
            BigDecimal usedKwh = driverUser.getUsedKwh();
            if (usedKwh == null) {
                usedKwh = BigDecimal.ZERO;
            }

            BigDecimal newAvailableKwh = availableKwh.add(kwhAmount);
            BigDecimal newUsedKwh = usedKwh.add(kwhAmount);

            // 使用 LambdaUpdateWrapper 只更新需要的字段
            LambdaUpdateWrapper<DriverUser> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(DriverUser::getId, driverId)
                    .set(DriverUser::getAvailableKwh, newAvailableKwh)
                    .set(DriverUser::getUsedKwh, newUsedKwh);
            driverUserService.update(updateWrapper);

            // 更新优惠券状态为已使用
            coupon.setStatus(1);
            this.updateById(coupon);

            log.info("用户 {} 使用优惠券 {} 换电成功，获得电量: {}度", driverId, couponId, kwhAmount);

            result.put("success", true);
            result.put("couponId", couponId);
            result.put("kwhAmount", kwhAmount);
            result.put("availableKwh", driverUser.getAvailableKwh());
            result.put("usedKwh", driverUser.getUsedKwh());
            result.put("message", "换电成功");

            return result;
        } catch (Exception e) {
            log.error("使用优惠券换电异常，driverId: {}, couponId: {}", driverId, couponId, e);
            result.put("message", "系统异常: " + e.getMessage());
            return result;
        } finally {
            if (lock != null && lock.isHeldByCurrentThread()) {
                redissonLockUtil.unlock(lock);
            }
        }
    }

}
