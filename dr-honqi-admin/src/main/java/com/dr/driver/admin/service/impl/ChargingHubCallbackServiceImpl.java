package com.dr.driver.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.dr.driver.service.entity.VehicleCharge;
import com.dr.driver.service.mapper.DriverFreeKwhCouponMapper;
import com.dr.driver.service.entity.DriverFreeKwhCoupon;
import com.dr.driver.admin.service.ChargingHubCallbackService;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.clients.charginghub.util.ChargingHubApiUtil;
import com.dr.driver.common.common.constant.RedisKeyConstant;
import com.dr.driver.service.service.VehicleChargeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * ChargingHub回调服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChargingHubCallbackServiceImpl implements ChargingHubCallbackService {

    private final DriverFreeKwhCouponMapper couponMapper;
    private final VehicleChargeService vehicleChargeService;
    private final RedisTemplate<String, String> redisTemplate;

    @Value("${charging-hub.client-key:}")
    private String clientKey;

    @Override
    public CommonResponse<String> handleCouponStatusCallback(String couponId, String referenceId, String status,
                                                      Long modifiedTs, Long timestamp, String checksum) {
        try {
            // 1. 构造payload（按照URL参数顺序: couponId, referenceId, status, modifiedTs, timestamp）
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("couponId", couponId);
            payload.put("referenceId", referenceId);
            payload.put("status", status);
            payload.put("modifiedTs", modifiedTs);
            payload.put("timestamp", timestamp);

            log.error("=== ChargingHub Callback DEBUG === clientKey={}, timestamp={}, payload={}, checksum={}", clientKey, timestamp, payload, checksum);

            // 2. 验证checksum（payload + clientKey + timestamp）
            boolean valid = ChargingHubApiUtil.verifyWebhookChecksum(payload, clientKey.trim(), timestamp, checksum);
            if (!valid) {
                log.error("ChargingHub回调校验失败: checksum={}", checksum);
                return CommonResponse.fail("Invalid checksum");
            }

            // 3. 检查时间戳是否有效
            if (!ChargingHubApiUtil.isValidTimestamp(timestamp)) {
                log.error("ChargingHub回调时间戳无效: timestamp={}", timestamp);
                return CommonResponse.fail("Invalid timestamp");
            }

            // 4. 更新优惠券状态
            DriverFreeKwhCoupon coupon = couponMapper.selectById(Long.parseLong(referenceId));
            if (coupon == null) {
                log.error("优惠券不存在: referenceId={}", referenceId);
                return CommonResponse.fail("Coupon not found");
            }

            // 映射状态: ACTIVE=0(未使用), USED=1, EXPIRED/REVOKED/VOID=2
            Integer newStatus = null;
            if ("ACTIVE".equals(status)) {
                newStatus = 0;
            } else if ("USED".equals(status)) {
                newStatus = 1;
            } else if ("EXPIRED".equals(status) || "REVOKED".equals(status) || "VOID".equals(status)) {
                newStatus = 2;
            }

            if (newStatus != null) {
                // 加分布式锁，防止定时任务和回调同时处理
                String lockKey = String.format(RedisKeyConstant.CHARGING_HUB_COUPON_LOCK_KEY, couponId);
                Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 30, TimeUnit.SECONDS);
                if (!Boolean.TRUE.equals(locked)) {
                    log.warn("优惠券正在处理中，跳过: couponId={}", couponId);
                    return CommonResponse.fail("Coupon is being processed");
                }

                try {
                    // 检查优惠券状态是否已更新
                    DriverFreeKwhCoupon currentCoupon = couponMapper.selectByIdAndCouponId(Long.parseLong(referenceId), couponId);
                    if (currentCoupon != null && currentCoupon.getStatus() != null && currentCoupon.getStatus() == newStatus) {
                        log.info("优惠券状态已是最新状态，跳过: couponId={}, status={}", couponId, newStatus);
                        return CommonResponse.success("OK");
                    }

                    // 更新优惠券状态
                    coupon.setStatus(newStatus);
                    couponMapper.updateById(coupon);
                    log.info("优惠券状态更新成功: referenceId={}, status={}", referenceId, status);

                    // 创建充电记录（状态为USED时，且之前未创建过）
                    if (newStatus == 1) {
                        // 检查是否已存在充电记录，避免重复创建
                        VehicleCharge existingCharge = vehicleChargeService.getOne(
                                new QueryWrapper<VehicleCharge>().eq("reference_id", referenceId)
                        );
                        if (existingCharge == null) {
                            VehicleCharge charge = new VehicleCharge();
                            charge.setDriverId(coupon.getDriverId());
                            charge.setType(1);
                            charge.setChargeAmount(coupon.getKwhAmount());
                            charge.setChargeFee(BigDecimal.ZERO);
                            charge.setOrderTime(java.time.LocalDateTime.now().toString());
                            charge.setChargeDate(LocalDate.now().toString());
                            charge.setCreateTime(LocalDateTime.now());
                            charge.setReferenceId(referenceId);
                            vehicleChargeService.save(charge);
                            log.info("优惠券已使用，创建充电记录: driverId={}, kwhAmount={}", coupon.getDriverId(), coupon.getKwhAmount());
                        } else {
                            log.info("充电记录已存在，跳过创建: referenceId={}", referenceId);
                        }
                    }
                } finally {
                    // 释放锁
                    redisTemplate.delete(lockKey);
                }
            }

            return CommonResponse.success("OK");
        } catch (Exception e) {
            log.error("处理ChargingHub回调异常", e);
            return CommonResponse.fail(e.getMessage());
        }
    }
}