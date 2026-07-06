package com.dr.honqi.service.schedule.executor;

import com.dr.honqi.service.entity.DriverVehicleOrder;
import com.dr.honqi.service.entity.DriverVehicleOrderEventDetail;
import com.dr.honqi.service.entity.SysScheduleTask;
import com.dr.honqi.service.schedule.TaskExecutor;
import com.dr.honqi.service.schedule.TaskResult;
import com.dr.honqi.service.service.DriverVehicleOrderEventDetailService;
import com.dr.honqi.service.service.DriverVehicleOrderService;
import com.dr.honqi.service.service.VehicleHonqiService;
import com.dr.honqi.common.clients.dragonrisehk.strategy.AppHistoricalDataStrategy;
import com.dr.honqi.common.clients.dragonrisehk.model.request.AppHistoricalDataRequest;
import com.dr.honqi.common.clients.dragonrisehk.model.response.AppHistoricalDataResponse;
import com.dr.honqi.common.clients.CommonResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 订单里程分割定时任务执行器
 * 每天凌晨00:00执行，将跨天订单的里程按天分割
 *
 * @author lizhuoqiong
 * @since 2026-05-15
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderSplitTaskExecutor implements TaskExecutor {

    private final DriverVehicleOrderEventDetailService driverVehicleOrderEventDetailService;
    private final DriverVehicleOrderService driverVehicleOrderService;
    private final AppHistoricalDataStrategy appHistoricalDataStrategy;
    private final VehicleHonqiService vehicleService;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        StringBuilder errorMessage = new StringBuilder();

        try {
            // 解析taskParams获取订单ID（手动测试用）
            String taskParams = task.getTaskParams();
            List<Long> testOrderIds = null;
            boolean isManualMode = false;
            if (taskParams != null && !taskParams.isEmpty()) {
                testOrderIds = parseOrderIds(taskParams);
                if (testOrderIds != null && !testOrderIds.isEmpty()) {
                    isManualMode = true;
                    log.info("手动模式，处理订单ID: {}", testOrderIds);
                }
            }

            // 获取今天的日期
            LocalDate today = LocalDate.now();
            LocalDate yesterday = today.minusDays(1);

            List<DriverVehicleOrder> orders;
            if (isManualMode) {
                log.info("手动模式，处理订单ID: {}", testOrderIds);
                // 手动模式：根据订单ID查询指定订单，不限制状态
                // 直接重新计算，从actualPickupTime到actualReturnTime按天分割
                orders = driverVehicleOrderService.lambdaQuery()
                        .in(DriverVehicleOrder::getId, testOrderIds)
                        .isNotNull(DriverVehicleOrder::getActualPickupTime)
                        .list();

                log.info("手动模式找到 {} 个订单", orders.size());

                // 手动模式：重新计算订单里程
                for (DriverVehicleOrder order : orders) {
                    try {
                        recalculateOrderMileage(order);
                        successCount.incrementAndGet();
                    } catch (Exception e) {
                        failCount.incrementAndGet();
                        appendError(errorMessage, order.getId(), e.getMessage(), 500);
                        log.error("订单 {} 重新计算失败: {}", order.getId(), e.getMessage(), e);
                    }
                }

                return buildResult(successCount, failCount, errorMessage, startTime);
            } else {
                log.info("自动模式执行订单里程分割任务，今天: {}, 昨天: {}", today, yesterday);
                // 自动模式：查询所有运行中的订单（order_status=0）且 actual_pickup_time 不为 null
                orders = driverVehicleOrderService.lambdaQuery()
                        .eq(DriverVehicleOrder::getOrderStatus, 0)
                        .isNotNull(DriverVehicleOrder::getActualPickupTime)
                        .list();
            }

            if (orders.isEmpty()) {
                log.info("没有需要分割的订单");
                return TaskResult.success("没有需要分割的订单", null, null, System.currentTimeMillis() - startTime);
            }

            log.info("找到 {} 个订单", orders.size());

            // 2. 对每个订单执行分割
            for (DriverVehicleOrder order : orders) {
                try {
                    // 检查 lastSplitTime，如果已经是今天则跳过
                    LocalDateTime lastSplitTime = order.getLastSplitTime();
                    if (lastSplitTime != null && lastSplitTime.toLocalDate().isEqual(today)) {
                        log.info("订单 {} lastSplitTime={} 是今天，跳过", order.getId(), lastSplitTime);
                        continue;
                    }

                    // 计算需要分割的日期范围：从 lastSplitTime 开始到昨天
                    // lastSplitTime 表示下一次要处理的日期（如 2026-06-29 00:00:00 表示要处理29号）
                    LocalDate startSplitDate = lastSplitTime != null ? lastSplitTime.toLocalDate() : order.getActualPickupTime().toLocalDate();
                    LocalDate endSplitDate = yesterday;

                    // 如果开始日期大于结束日期，说明不需要分割
                    if (startSplitDate.isAfter(endSplitDate)) {
                        log.info("订单 {} 开始日期 {} > 结束日期 {}，跳过", order.getId(), startSplitDate, endSplitDate);
                        continue;
                    }

                    log.info("订单 {} 开始分割，范围: {} ~ {}", order.getId(), startSplitDate, endSplitDate);

                    // 按天分割
                    LocalDate currentDate = startSplitDate;
                    while (!currentDate.isAfter(endSplitDate)) {
                        DriverVehicleOrderEventDetail result = driverVehicleOrderEventDetailService.splitOrderMileage(order.getId(), currentDate);
                        if (result != null) {
                            successCount.incrementAndGet();
                            log.info("订单 {} 日期 {} 分割成功，里程: {}", order.getId(), currentDate, result.getSplitMileage());
                        }
                        currentDate = currentDate.plusDays(1);
                    }
                } catch (Exception e) {
                    failCount.incrementAndGet();
                    appendError(errorMessage, order.getId(), e.getMessage(), 500);
                    log.error("订单 {} 分割失败: {}", order.getId(), e.getMessage(), e);
                }
            }

            return buildResult(successCount, failCount, errorMessage, startTime);

        } catch (Exception e) {
            log.error("执行订单里程分割任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(), null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    /**
     * 手动模式重新计算订单里程
     * 从actualPickupTime到actualReturnTime按天分割，保存多条记录到driver_vehicle_order_event_detail表
     */
    private void recalculateOrderMileage(DriverVehicleOrder order) {
        Long orderId = order.getId();
        log.info("开始重新计算订单 {} 里程", orderId);

        LocalDateTime actualPickupTime = order.getActualPickupTime();
        LocalDateTime actualReturnTime = order.getActualReturnTime();

        // 检查取车时间
        if (actualPickupTime == null) {
            log.warn("订单 {} 取车时间为空，跳过", orderId);
            return;
        }

        log.info("订单 {} 取车时间: {}, 还车时间: {}", orderId, actualPickupTime, actualReturnTime);

        // 先删除该订单的所有分割记录
        log.info("订单 {} 开始重新计算分割，先删除历史记录", orderId);
        deleteExistingSplitRecords(orderId);

        // 确定结束时间：如果已还车用actualReturnTime，否则用昨天23:59:59
        LocalDateTime endTime;
        if (actualReturnTime != null) {
            endTime = actualReturnTime;
        } else {
            endTime = LocalDate.now().minusDays(1).atTime(23, 59, 59);
        }

        // 如果结束时间 <= 开始时间，说明没有需要分割的里程
        if (endTime.isBefore(actualPickupTime) || endTime.isEqual(actualPickupTime)) {
            log.warn("订单 {} 结束时间 <= 开始时间，跳过", orderId);
            return;
        }

        // 获取车牌号
        String licensePlate = getLicensePlateByOrderId(orderId);
        if (licensePlate == null) {
            log.error("订单 {} 车牌号为空", orderId);
            return;
        }

        // 获取所有需要分割的日期
        LocalDate startDate = actualPickupTime.toLocalDate();
        LocalDate endDate = endTime.toLocalDate();

        BigDecimal totalMileage = BigDecimal.ZERO;

        // 按天循环分割
        LocalDate currentDate = startDate;
        LocalDateTime splitStartTime = actualPickupTime;

        while (!currentDate.isAfter(endDate)) {
            // 计算本次分割的开始和结束时间
            LocalDateTime splitEndTime;

            // 当startDate==endDate时（同一天取还车），特殊处理
            if (startDate.equals(endDate)) {
                // 同一天：从实际取车时间到实际还车时间
                splitStartTime = actualPickupTime;
                splitEndTime = endTime;
            } else if (currentDate.equals(startDate)) {
                // 第一天：从取车时间到当天23:59:59
                splitEndTime = currentDate.atTime(23, 59, 59);
            } else if (currentDate.equals(endDate)) {
                // 最后一天（还车日）：从当天00:00到实际还车时间
                splitStartTime = currentDate.atTime(0, 0, 0);
                splitEndTime = endTime;
            } else {
                // 中间天：全天
                splitEndTime = currentDate.atTime(23, 59, 59);
            }

            // 确保结束时间不超过endTime
            if (splitEndTime.isAfter(endTime)) {
                splitEndTime = endTime;
            }

            // 如果开始时间 >= 结束时间，跳过
            if (splitStartTime.isAfter(splitEndTime)) {
                currentDate = currentDate.plusDays(1);
                splitStartTime = splitEndTime.plusSeconds(1);
                continue;
            }

            // 调用接口获取里程
            AppHistoricalDataRequest request = new AppHistoricalDataRequest();
            request.setPlate(licensePlate);
            request.setStartTime(splitStartTime.format(FORMATTER));
            request.setEndTime(splitEndTime.format(FORMATTER));

            BigDecimal mileage = BigDecimal.ZERO;
            try {
                CommonResponse<AppHistoricalDataResponse> response = appHistoricalDataStrategy.invoke(request);
                if (response != null && response.isSuccess() && response.getData() != null
                        && response.getData().getResultMessage() != null
                        && response.getData().getResultMessage().getData() != null) {
                    for (AppHistoricalDataResponse.TripData tripData : response.getData().getResultMessage().getData()) {
                        if (tripData.getD_km() != null && !tripData.getD_km().isEmpty()) {
                            mileage = mileage.add(BigDecimal.valueOf(Double.parseDouble(tripData.getD_km())));
                        }
                    }
                }
            } catch (Exception e) {
                log.error("调用历史轨迹接口失败: {}", e.getMessage(), e);
            }

            // 保存分割记录（里程为0也保存，用于统计出勤），如果是最后一天（还车日）isTruncate=0，否则=1
            boolean isLastDay = currentDate.equals(endDate);
            if (mileage == null) {
                mileage = BigDecimal.ZERO;
            }
            saveOrderEventDetail(order, currentDate, splitStartTime, splitEndTime, mileage, isLastDay);
            if (mileage.compareTo(BigDecimal.ZERO) > 0) {
                totalMileage = totalMileage.add(mileage);
            }
            log.info("订单 {} 日期 {} 分割完成，里程: {}, isTruncate: {}", orderId, currentDate, mileage, isLastDay ? 0 : 1);

            // 准备下一次分割：推进到下一天
            currentDate = currentDate.plusDays(1);
            splitStartTime = currentDate.atTime(0, 0, 0);
        }

        // 更新订单的drivingMileage
        if (totalMileage.compareTo(BigDecimal.ZERO) > 0) {
            DriverVehicleOrder updateOrder = new DriverVehicleOrder();
            updateOrder.setId(orderId);
            updateOrder.setDrivingMileage(totalMileage);
            // 更新lastSplitTime为实际结束时间
            updateOrder.setLastSplitTime(endTime.plusDays(1).withHour(0).withMinute(0).withSecond(0));
            driverVehicleOrderService.updateById(updateOrder);
            log.info("订单 {} 累计里程更新为: {}", orderId, totalMileage);
        }
    }

    /**
     * 先删除该订单的所有分割记录
     */
    private void deleteExistingSplitRecords(Long orderId) {
        // 删除该订单的所有分割记录
        driverVehicleOrderEventDetailService.lambdaUpdate()
                .eq(DriverVehicleOrderEventDetail::getOriginalOrderId, orderId)
                .remove();
        log.info("订单 {} 的历史分割记录已删除", orderId);
    }

    /**
     * 保存订单分割明细记录
     * @param isLastDay 是否是还车日（最后一天）
     */
    private void saveOrderEventDetail(DriverVehicleOrder order, LocalDate splitDate, LocalDateTime startTime, LocalDateTime endTime, BigDecimal mileage, boolean isLastDay) {
        // 检查是否已存在记录
        DriverVehicleOrderEventDetail existing = driverVehicleOrderEventDetailService.lambdaQuery()
                .eq(DriverVehicleOrderEventDetail::getOriginalOrderId, order.getId())
                .eq(DriverVehicleOrderEventDetail::getSplitDate, splitDate)
                .one();

        if (existing != null) {
            // 更新现有记录（里程可能变化，只更新里程字段，不累加）
            existing.setStartTime(startTime);
            existing.setEndTime(endTime);
            existing.setSplitMileage(mileage);
            existing.setIsTruncate(isLastDay ? 0 : 1);
            existing.setUpdateTime(LocalDateTime.now());
            driverVehicleOrderEventDetailService.updateById(existing);
            log.info("订单 {} 日期 {} 更新分割记录，里程: {}, isTruncate: {}", order.getId(), splitDate, mileage, isLastDay ? 0 : 1);
            // 更新 lastSplitTime，避免重复处理
            DriverVehicleOrder updateOrder = new DriverVehicleOrder();
            updateOrder.setId(order.getId());
            updateOrder.setLastSplitTime(splitDate.plusDays(1).atTime(0, 0, 0));
            driverVehicleOrderService.updateById(updateOrder);
        } else {
            // 新增记录
            DriverVehicleOrderEventDetail detail = new DriverVehicleOrderEventDetail();
            detail.setOriginalOrderId(order.getId());
            detail.setDriverId(order.getDriverId());
            detail.setVehicleId(order.getVehicleId());
            detail.setSplitDate(splitDate);
            detail.setStartTime(startTime);
            detail.setEndTime(endTime);
            detail.setSplitMileage(mileage);
            detail.setPosAmount(BigDecimal.ZERO);
            detail.setPosCount(0);
            detail.setCashAmount(BigDecimal.ZERO);
            detail.setCashCount(0);
            detail.setRwbAmount(BigDecimal.ZERO);
            // 最后一天（还车日）是截断=0，其他天是截断=1
            detail.setIsTruncate(isLastDay ? 0 : 1);
            detail.setPosSettleStatus(0);
            detail.setDailySettleStatus(1);  // 已结算公里数
            detail.setCreateTime(LocalDateTime.now());
            detail.setUpdateTime(LocalDateTime.now());
            driverVehicleOrderEventDetailService.save(detail);
            log.info("订单 {} 新增分割记录，日期: {}，里程: {}, isTruncate: {}", order.getId(), splitDate, mileage, isLastDay ? 0 : 1);
        }
    }

    /**
     * 根据订单ID获取车牌号
     */
    private String getLicensePlateByOrderId(Long orderId) {
        DriverVehicleOrder order = driverVehicleOrderService.getById(orderId);
        if (order == null || order.getVehicleId() == null) {
            return null;
        }
        // 通过vehicleId获取车牌号
        com.dr.honqi.service.entity.VehicleHonqi vehicle = vehicleService.getById(order.getVehicleId());
        if (vehicle == null) {
            return null;
        }
        return vehicle.getLicensePlate();
    }

    /**
     * 检查订单是否可以在指定日期分割
     */
    private boolean checkCanSplit(DriverVehicleOrder order, LocalDate splitDate) {
        // 如果已还车，检查还车日期是否在分割日期之后
        if (order.getActualReturnTime() != null) {
            LocalDate returnDate = order.getActualReturnTime().toLocalDate();
            // 如果还车日期在分割日期之前，说明之前已经处理过了
            if (returnDate.isBefore(splitDate)) {
                return false;
            }
        }

        // 获取开始时间（首次为 actualPickupTime，否则为 lastSplitTime）
        LocalDateTime startTime = order.getLastSplitTime();
        if (startTime == null) {
            startTime = order.getActualPickupTime();
        }

        // 如果开始时间在分割日期之后，跳过
        if (startTime.toLocalDate().isAfter(splitDate)) {
            return false;
        }

        return true;
    }

    /**
     * 处理历史分割（处理多天未分割的情况）
     * 在主流程分割后，从数据库重新查询订单以获取更新后的lastSplitTime
     */
    private void processHistoricalSplitsAfterMain(List<DriverVehicleOrder> orders, LocalDate splitDate,
                                      AtomicInteger successCount, AtomicInteger failCount, StringBuilder errorMessage) {
        for (DriverVehicleOrder order : orders) {
            try {
                // 从数据库重新查询，获取更新后的lastSplitTime
                DriverVehicleOrder currentOrder = driverVehicleOrderService.getById(order.getId());
                if (currentOrder == null || currentOrder.getOrderStatus() == 1) {
                    continue;
                }

                // 从更新后的lastSplitTime下一天开始，到splitDate，循环分割
                LocalDateTime lastSplitTime = currentOrder.getLastSplitTime();
                if (lastSplitTime == null) {
                    lastSplitTime = currentOrder.getActualPickupTime();
                }

                LocalDate nextDate = lastSplitTime.toLocalDate();
                while (!nextDate.isAfter(splitDate)) {
                    DriverVehicleOrder checkOrder = driverVehicleOrderService.getById(order.getId());
                    if (checkOrder == null || checkOrder.getOrderStatus() == 1) {
                        break;
                    }

                    DriverVehicleOrderEventDetail result = driverVehicleOrderEventDetailService.splitOrderMileage(order.getId(), nextDate);
                    if (result != null) {
                        successCount.incrementAndGet();
                        log.info("订单 {} 历史分割成功，日期: {}, 里程: {}",
                                order.getId(), nextDate, result.getSplitMileage());
                    }

                    nextDate = nextDate.plusDays(1);
                }
            } catch (Exception e) {
                failCount.incrementAndGet();
                appendError(errorMessage, order.getId(), e.getMessage(), 500);
                log.error("订单 {} 历史分割失败: {}", order.getId(), e.getMessage(), e);
            }
        }
    }

    /**
     * 处理历史分割（处理多天未打卡的情况）
     * @deprecated 使用 processHistoricalSplitsAfterMain 代替
     */
    @Deprecated
    private void processHistoricalSplits(List<DriverVehicleOrder> orders, LocalDate splitDate,
                                   AtomicInteger successCount, AtomicInteger failCount, StringBuilder errorMessage) {
        for (DriverVehicleOrder order : orders) {
            try {
                // 从actualPickupTime或lastSplitTime的下一天开始分割
                LocalDateTime lastSplitTime = order.getLastSplitTime();
                if (lastSplitTime == null) {
                    lastSplitTime = order.getActualPickupTime();
                }

                // 从上次分割日期开始，到splitDate前一天，循环分割
                LocalDate nextDate = lastSplitTime.toLocalDate();
                while (nextDate.isBefore(splitDate)) {
                    DriverVehicleOrder currentOrder = driverVehicleOrderService.getById(order.getId());
                    if (currentOrder == null || currentOrder.getOrderStatus() == 1) {
                        break;
                    }

                    DriverVehicleOrderEventDetail result = driverVehicleOrderEventDetailService.splitOrderMileage(order.getId(), nextDate);
                    if (result != null) {
                        successCount.incrementAndGet();
                        log.info("订单 {} 历史分割成功，日期: {}, 里程: {}",
                                order.getId(), nextDate, result.getSplitMileage());
                    }

                    nextDate = nextDate.plusDays(1);
                }
            } catch (Exception e) {
                failCount.incrementAndGet();
                appendError(errorMessage, order.getId(), e.getMessage(), 500);
                log.error("订单 {} 历史分割失败: {}", order.getId(), e.getMessage(), e);
            }
        }
    }

    /**
     * 解析taskParams中的订单ID
     * 支持JSON格式：{"orderIds": "1,2,3"}
     */
    private List<Long> parseOrderIds(String taskParams) {
        if (taskParams == null || taskParams.isEmpty()) {
            return null;
        }
        try {
            // 尝试解析JSON格式 {"orderIds": "1,2,3"}
            if (taskParams.trim().startsWith("{")) {
                JSONObject json = JSON.parseObject(taskParams);
                String orderIdsStr = json.getString("orderIds");
                if (orderIdsStr != null && !orderIdsStr.isEmpty()) {
                    List<Long> orderIds = new ArrayList<>();
                    String[] idArray = orderIdsStr.split(",");
                    for (String id : idArray) {
                        String trimmed = id.trim();
                        if (!trimmed.isEmpty()) {
                            orderIds.add(Long.parseLong(trimmed));
                        }
                    }
                    return orderIds.isEmpty() ? null : orderIds;
                }
                return null;
            }

            // 兼容旧格式：orderIds=1,2,3 或 1,2,3
            String idsStr = taskParams.trim();
            if (idsStr.toLowerCase().startsWith("orderids=")) {
                idsStr = idsStr.substring(8);
            }

            // 按逗号分隔并解析
            List<Long> orderIds = new ArrayList<>();
            String[] idArray = idsStr.split(",");
            for (String id : idArray) {
                String trimmed = id.trim();
                if (!trimmed.isEmpty()) {
                    orderIds.add(Long.parseLong(trimmed));
                }
            }
            return orderIds.isEmpty() ? null : orderIds;
        } catch (Exception e) {
            log.error("解析订单ID失败: {}, error: {}", taskParams, e.getMessage(), e);
            return null;
        }
    }

    private void appendError(StringBuilder errorMsg, Long orderId, String reason, int maxLength) {
        if (errorMsg.length() < maxLength) {
            String part = "订单ID:" + orderId + "[" + reason + "];";
            if (errorMsg.length() + part.length() > maxLength) {
                errorMsg.append("...");
            } else {
                errorMsg.append(part);
            }
        }
    }

    private TaskResult buildResult(AtomicInteger successCount, AtomicInteger failCount, StringBuilder errorMessage, long startTime) {
        if (failCount.get() > 0) {
            return TaskResult.failure("部分失败，成功:" + successCount.get() + "，失败:" + failCount.get(),
                    null, null, System.currentTimeMillis() - startTime, null);
        }
        return TaskResult.success("全部成功，数量:" + successCount.get(), null, null, System.currentTimeMillis() - startTime);
    }

    @Override
    public String getTaskType() {
        return "ORDER_SPLIT";
    }
}