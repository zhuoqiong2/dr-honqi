package com.dr.driver.service.schedule.executor;

import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.clients.charginghub.model.request.ChargingHubCouponDetailRequest;
import com.dr.driver.common.clients.charginghub.model.response.ChargingHubCouponDetailResponse;
import com.dr.driver.common.clients.charginghub.strategy.ChargingHubCouponDetailStrategy;
import com.dr.driver.service.entity.DriverFreeKwhCoupon;
import com.dr.driver.service.entity.VehicleCharge;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.DriverFreeKwhCouponService;
import com.dr.driver.service.service.VehicleChargeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ChargingHub优惠券状态同步定时任务执行器
 * 每5分钟执行一次，查询未使用且未过期的优惠券状态，同步更新本地状态
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChargingHubCouponStatusSyncTaskExecutor implements TaskExecutor {

    @Value("${charging-hub.client-id:DRAGONRISE}")
    private String clientId;

    private final ChargingHubCouponDetailStrategy couponDetailStrategy;
    private final DriverFreeKwhCouponService freeKwhCouponService;
    private final VehicleChargeService vehicleChargeService;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        AtomicInteger updateCount = new AtomicInteger(0);

        try {
            // 查询未使用且未过期的优惠券
            LocalDateTime now = LocalDateTime.now();
            List<DriverFreeKwhCoupon> coupons = freeKwhCouponService.lambdaQuery()
                    .eq(DriverFreeKwhCoupon::getStatus, 0)
                    .gt(DriverFreeKwhCoupon::getExpireTime, now)
                    .isNotNull(DriverFreeKwhCoupon::getCouponId)
                    .list();

            if (coupons == null || coupons.isEmpty()) {
                return TaskResult.success("没有需要同步的优惠券", null, null, System.currentTimeMillis() - startTime);
            }

            log.info("开始同步ChargingHub优惠券状态，数量: {}", coupons.size());

            for (DriverFreeKwhCoupon coupon : coupons) {
                try {
                    String couponId = coupon.getCouponId();
                    if (couponId == null || couponId.isEmpty()) {
                        continue;
                    }

                    // 调用ChargingHub查询优惠券详情
                    ChargingHubCouponDetailRequest request = new ChargingHubCouponDetailRequest();
                    request.setClientId(clientId);
                    request.setCouponId(couponId);

                    log.info("查询优惠券详情: clientId={}, couponId={}", clientId, couponId);

                    CommonResponse<ChargingHubCouponDetailResponse> response = couponDetailStrategy.invoke(request);

                    if (response.isSuccess() && response.getData() != null) {
                        String status = response.getData().getStatus();
                        Integer newStatus = mapStatus(status);

                        if (newStatus != null && !newStatus.equals(coupon.getStatus())) {
                            // 状态不一致，更新本地状态
                            freeKwhCouponService.updateCouponStatus(coupon.getId(), newStatus);
                            updateCount.incrementAndGet();
                            log.info("优惠券 {} 状态更新: {} -> {}", couponId, coupon.getStatus(), newStatus);

                            // 状态为USED(1)时，创建充电记录
                            if (1 == newStatus) {
                                VehicleCharge charge = new VehicleCharge();
                                charge.setDriverId(coupon.getDriverId());
                                charge.setType(1);
                                charge.setChargeAmount(coupon.getKwhAmount());
                                charge.setChargeFee(BigDecimal.ZERO);
                                charge.setOrderTime(java.time.LocalDateTime.now().toString());
                                charge.setChargeDate(LocalDate.now().toString());
                                charge.setCreateTime(LocalDateTime.now());
                                charge.setReferenceId(couponId);
                                vehicleChargeService.save(charge);
                                log.info("优惠券已使用，创建充电记录: driverId={}, kwhAmount={}", coupon.getDriverId(), coupon.getKwhAmount());
                            }
                        }
                        successCount.incrementAndGet();
                    } else {
                        failCount.incrementAndGet();
                        log.warn("优惠券 {} 查询失败: {}", couponId, response.getMsg());
                    }
                } catch (Exception e) {
                    failCount.incrementAndGet();
                    log.error("优惠券 {} 同步异常: {}", coupon.getCouponId(), e.getMessage());
                }
            }

            if (failCount.get() > 0) {
                return TaskResult.failure("部分成功，成功:" + successCount.get() + "，失败:" + failCount.get() + "，更新:" + updateCount.get(),
                        null, null, System.currentTimeMillis() - startTime, null);
            }
            return TaskResult.success("全部成功，总数:" + coupons.size() + "，更新:" + updateCount.get(), null, null, System.currentTimeMillis() - startTime);

        } catch (Exception e) {
            log.error("ChargingHub优惠券状态同步任务异常: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(), null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    /**
     * 将ChargingHub状态映射为本地状态
     * 本地状态: 0-未使用, 1-已使用, 2-已过期
     */
    private Integer mapStatus(String hubStatus) {
        if (hubStatus == null) {
            return null;
        }
        // 映射状态: ACTIVE=0(未使用), USED=1, EXPIRED/REVOKED/VOID=2
        switch (hubStatus) {
            case "ACTIVE":
                return 0;
            case "USED":
                return 1;
            case "EXPIRED":
            case "REVOKED":
            case "VOID":
                return 2;
            default:
                return null;
        }
    }

    @Override
    public String getTaskType() {
        return "CHARGING_HUB_COUPON_STATUS_SYNC";
    }
}