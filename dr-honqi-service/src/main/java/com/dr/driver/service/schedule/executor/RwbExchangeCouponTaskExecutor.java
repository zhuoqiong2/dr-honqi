package com.dr.driver.service.schedule.executor;

import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.DriverRwbExchangeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/**
 * RWB兑换优惠券定时任务
 * 每天凌晨执行，将司机账户中的RWB按照配置的比例兑换为电量优惠券
 * 规则：
 * 1. RWB余额需要超过兑换门槛
 * 2. 按照配置的比例将RWB兑换为电量度数
 * 3. 扣除司机账户中的RWB
 * 4. 发放电量优惠券到司机账户
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RwbExchangeCouponTaskExecutor implements TaskExecutor {

    private final DriverRwbExchangeService rwbExchangeService;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        log.info("开始执行RWB兑换优惠券任务");

        try {
            Map<String, Object> result = rwbExchangeService.exchangeRwbToCoupon();

            boolean success = (boolean) result.getOrDefault("success", false);
            if (success) {
                int totalDrivers = (int) result.getOrDefault("totalDrivers", 0);
                int successCount = (int) result.getOrDefault("successCount", 0);
                int failCount = (int) result.getOrDefault("failCount", 0);
                int skipCount = (int) result.getOrDefault("skipCount", 0);
                BigDecimal totalRwbExchanged = (BigDecimal) result.getOrDefault("totalRwbExchanged", BigDecimal.ZERO);
                BigDecimal totalKwhGenerated = (BigDecimal) result.getOrDefault("totalKwhGenerated", BigDecimal.ZERO);

                log.info("RWB兑换优惠券任务执行完成，总司机数: {}, 成功: {}, 失败: {}, 跳过: {}, 兑换RWB: {}, 生成电量: {}",
                        totalDrivers, successCount, failCount, skipCount, totalRwbExchanged, totalKwhGenerated);

                return TaskResult.success(
                        "RWB兑换优惠券任务执行完成，成功: " + successCount + ", 失败: " + failCount + ", 跳过: " + skipCount +
                        ", 兑换RWB: " + totalRwbExchanged + ", 生成电量: " + totalKwhGenerated,
                        null, null, System.currentTimeMillis() - startTime);
            } else {
                String message = (String) result.getOrDefault("message", "任务执行失败");
                log.error("RWB兑换优惠券任务执行失败: {}", message);
                return TaskResult.failure("任务执行失败: " + message,
                        null, null, System.currentTimeMillis() - startTime, null);
            }
        } catch (Exception e) {
            log.error("RWB兑换优惠券任务异常: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行异常: " + e.getMessage(),
                    null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    @Override
    public String getTaskType() {
        return "RWB_EXCHANGE_COUPON";
    }
}
