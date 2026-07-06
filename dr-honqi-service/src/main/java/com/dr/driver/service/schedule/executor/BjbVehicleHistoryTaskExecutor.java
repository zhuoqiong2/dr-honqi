package com.dr.driver.service.schedule.executor;

import com.dr.driver.common.clients.dragonrisehk.model.request.AppHistoricalDataRequest;
import com.dr.driver.common.clients.dragonrisehk.model.response.AppHistoricalDataResponse;
import com.dr.driver.common.clients.dragonrisehk.strategy.AppHistoricalDataStrategy;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.common.constant.RedisKeyConstant;
import com.dr.driver.service.entity.DriverVehicleOrder;
import com.dr.driver.service.entity.OrderWithVehicleInfo;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.OrderService;
import com.dr.driver.service.service.DriverVehicleOrderEventDetailService;
import com.dr.driver.service.mapper.DriverVehicleOrderEventDetailMapper;
import com.dr.driver.service.entity.DriverVehicleOrderEventDetail;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 历史轨迹数据定时任务执行器
 * 用于调用历史轨迹数据接口获取里程数据
 * 接口: /his_data/historical_data
 * 只更新订单的营运里程(mile_meter_total)，不再保存路径点数据
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BjbVehicleHistoryTaskExecutor implements TaskExecutor {

    private final OrderService orderService;
    private final DriverVehicleOrderEventDetailService driverVehicleOrderEventDetailService;
    private final DriverVehicleOrderEventDetailMapper driverVehicleOrderEventDetailMapper;
    private final AppHistoricalDataStrategy appHistoricalDataStrategy;
    private final RedisTemplate<String, String> redisTemplate;

    private final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final DateTimeFormatter DB_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        StringBuilder errorMessage = new StringBuilder();

        // 解析taskParams中的参数
        String taskParams = task.getTaskParams();
        List<Long> driverIds = null;
        List<Long> vids = null;
        String startTimeParam = null;
        String endTimeParam = null;

        if (taskParams != null && !taskParams.isEmpty()) {
            try {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode node = mapper.readTree(taskParams);
                driverIds = parseIds(node.get("driverIds"));
                vids = parseIds(node.get("vids"));
                startTimeParam = getTextValue(node, "startTime");
                endTimeParam = getTextValue(node, "endTime");
            } catch (Exception e) {
                log.warn("解析taskParams失败: {}", e.getMessage());
            }
        }

        log.error("司机id:{},车辆id:{},开始时间:{},结束时间:{}", driverIds, vids, startTimeParam, endTimeParam);

        try {
            // 根据条件查询订单
            List<OrderWithVehicleInfo> orders;
            // 如果有开始时间和结束时间，按时间范围查询
            if (startTimeParam != null && !startTimeParam.isEmpty() && endTimeParam != null && !endTimeParam.isEmpty()) {
                // 按条件查询
                orders = orderService.getOrdersByConditions(driverIds, vids, startTimeParam, endTimeParam);
                log.info("按条件查询订单: driverIds={}, vids={}, startTime={}, endTime={}, 数量={}",
                        driverIds, vids, startTimeParam, endTimeParam, orders.size());
            } else {
                // 查询已结单但未结算的订单（actual_return_time不为空且daily_settle_status为0或null）
                orders = orderService.getUnsettledOrdersWithVehicleInfo();
                log.info("查询已结单未结算订单数量: {}", orders.size());
            }

            if (orders.isEmpty()) {
                return TaskResult.success("没有需要处理的订单", null, null, System.currentTimeMillis() - startTime);
            }

            // 创建线程池
            int threadCount = Math.min(orders.size(), 10);
            ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
            CountDownLatch latch = new CountDownLatch(orders.size());

            // 创建final副本供lambda使用
            final List<Long> finalDriverIds = driverIds;
            final List<Long> finalVids = vids;
            final String finalStartTime = startTimeParam;
            final String finalEndTime = endTimeParam;

            // 遍历订单
            for (OrderWithVehicleInfo order : orders) {
                try {
                    // 使用外层解析的参数
                    if (finalDriverIds != null && !finalDriverIds.isEmpty() && finalVids != null && !finalVids.isEmpty()
                            && finalStartTime != null && !finalStartTime.isEmpty() && finalEndTime != null && !finalEndTime.isEmpty()) {
                        // 手动传入参数：逐个调用接口更新每个订单的里程
                        processOrderWithParams(order);
                    } else {
                        // 自动模式：从Redis获取上次时间或订单取车时间
                        processOrderAuto(order);
                    }

                    successCount.incrementAndGet();
                } catch (Exception e) {
                    log.error("处理订单失败，订单ID: {}, 错误: {}", order.getOrderId(), e.getMessage(), e);
                    failCount.incrementAndGet();
                    synchronized (errorMessage) {
                        errorMessage.append("订单ID: ").append(order.getOrderId()).append("，").append(e.getMessage()).append("；");
                    }
                } finally {
                    latch.countDown();
                }
            }

            // 等待完成
            try {
                latch.await(120, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                log.error("等待线程执行完成时发生异常: {}", e.getMessage(), e);
                Thread.currentThread().interrupt();
            }

            executorService.shutdown();
            try {
                if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                    executorService.shutdownNow();
                }
            } catch (InterruptedException e) {
                executorService.shutdownNow();
            }

            int finalSuccessCount = successCount.get();
            int finalFailCount = failCount.get();
            String finalErrorMessage = errorMessage.length() > 0 ? errorMessage.toString() : null;

            if (finalFailCount > 0) {
                return TaskResult.failure("部分订单处理失败，成功: " + finalSuccessCount + ", 失败: " + finalFailCount + ", 错误: " + finalErrorMessage,
                        null, null, System.currentTimeMillis() - startTime, null);
            } else {
                return TaskResult.success("所有订单处理成功，数量: " + finalSuccessCount,
                        null, null, System.currentTimeMillis() - startTime);
            }
        } catch (Exception e) {
            log.error("执行历史轨迹数据任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(),
                    null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    /**
     * 自动模式：根据Redis或订单时间查询
     */
    private void processOrderAuto(OrderWithVehicleInfo order) {
        Long orderId = order.getOrderId();
        Long vehicleId = order.getVehicleId();
        String licensePlate = order.getLicensePlate();
        String orderNo = order.getOrderNo();

        log.info("开始处理订单，订单ID: {}, 车辆ID: {}, 车牌号: {}", orderId, vehicleId, licensePlate);

        AppHistoricalDataRequest historyRequest = new AppHistoricalDataRequest();

        // 优先使用lastSplitTime，如果为空则用actualPickupTime
        String startTimeStr;
        if (order.getLastSplitTime() != null && !order.getLastSplitTime().isEmpty()) {
            startTimeStr = order.getLastSplitTime().length() > 16 ? order.getLastSplitTime().substring(0, 16) : order.getLastSplitTime();
        } else {
            startTimeStr = order.getActualPickupTime() != null && !order.getActualPickupTime().isEmpty()
                    ? (order.getActualPickupTime().length() > 16 ? order.getActualPickupTime().substring(0, 16) : order.getActualPickupTime())
                    : null;
        }

        if (startTimeStr != null) {
            historyRequest.setStartTime(startTimeStr);
        }

        // 使用actualReturnTime作为结束时间
        if (order.getActualReturnTime() != null && !order.getActualReturnTime().isEmpty()) {
            String returnTime = order.getActualReturnTime().length() > 16 ? order.getActualReturnTime().substring(0, 16) : order.getActualReturnTime();
            historyRequest.setEndTime(returnTime);
        }

        // 如果开始时间等于结束时间，说明车辆未实际使用，直接标记为已结算
        String startTime = historyRequest.getStartTime();
        String endTime = historyRequest.getEndTime();
        if (startTime != null && endTime != null && startTime.compareTo(endTime) == 0) {
            log.info("订单 {} 取车时间与还车时间相同，车辆未实际使用，直接标记为已结算", orderNo);
            DriverVehicleOrder updateOrder = new DriverVehicleOrder();
            updateOrder.setId(orderId);
            updateOrder.setDailySettleStatus(1);
            updateOrder.setUpdateTime(LocalDateTime.now());
            orderService.updateById(updateOrder);
            log.info("订单ID: {} 已标记为已结算，dailySettleStatus=1", orderId);
            return;
        }

        // 如果开始时间大于结束时间，跳过该订单
        if (startTime != null && endTime != null && startTime.compareTo(endTime) > 0) {
            log.warn("订单 {} 时间范围异常，跳过计算。开始时间: {}, 结束时间: {}", orderNo, startTime, endTime);
            return;
        }

        historyRequest.setPlate(licensePlate);

        String redisKey = String.format(RedisKeyConstant.HISTORICAL_DATA_LAST_ENDTIME_KEY, orderNo);

        // 调用接口并处理结果
        callHistoryApiAndUpdate(order, historyRequest, redisKey);
    }

    /**
     * 手动模式：根据传入的时间范围查询
     */
    private void processOrderWithParams(OrderWithVehicleInfo order) {
        Long orderId = order.getOrderId();
        String licensePlate = order.getLicensePlate();
        String orderNo = order.getOrderNo();

        //取车时间
        String actualPickupTime = LocalDateTime.parse(order.getActualPickupTime(), DB_FORMATTER).format(FORMATTER);

        //还车时间
        String actualReturnTime = LocalDateTime.parse(order.getActualReturnTime(), DB_FORMATTER).format(FORMATTER);


        log.info("手动模式处理订单，订单ID: {}, 车牌号: {}, 时间范围: {} - {}", orderId, licensePlate, actualPickupTime, actualReturnTime);

        AppHistoricalDataRequest historyRequest = new AppHistoricalDataRequest();
        historyRequest.setStartTime(actualPickupTime);
        historyRequest.setEndTime(actualReturnTime);
        historyRequest.setPlate(licensePlate);

        String redisKey = "manual_" + orderNo;

        // 调用接口并处理结果
        callHistoryApiAndUpdate(order, historyRequest, redisKey);
    }

    /**
     * 调用历史轨迹API并更新订单里程
     */
    private void callHistoryApiAndUpdate(OrderWithVehicleInfo order, AppHistoricalDataRequest historyRequest, String redisKey) {
        Long orderId = order.getOrderId();
        String licensePlate = order.getLicensePlate();
        String orderNo = order.getOrderNo();

        try {
            // 获取开始时间和结束时间
            String startTime = historyRequest.getStartTime();
            String endTime = historyRequest.getEndTime();

            // 解析为LocalDateTime
            LocalDateTime pickupDateTime = LocalDateTime.parse(startTime, FORMATTER);
            LocalDateTime returnDateTime = LocalDateTime.parse(endTime, FORMATTER);

            // 检查是否跨天
            LocalDate pickupDate = pickupDateTime.toLocalDate();
            LocalDate returnDate = returnDateTime.toLocalDate();

            // 按天循环分割，避免跨天记录
            LocalDateTime splitStartTime = pickupDateTime;
            LocalDate currentDate = pickupDate;
            BigDecimal totalMileage = BigDecimal.ZERO;

            while (!currentDate.isAfter(returnDate)) {
                // 计算本次分割的开始和结束时间
                LocalDateTime dayStartTime;
                LocalDateTime dayEndTime;

                if (currentDate.equals(pickupDate)) {
                    // 第一天：从取车时间到当天23:59:59
                    dayStartTime = pickupDateTime;
                    dayEndTime = currentDate.atTime(23, 59, 59);
                } else if (currentDate.equals(returnDate)) {
                    // 最后一天：从当天00:00到还车时间
                    dayStartTime = currentDate.atTime(0, 0, 0);
                    dayEndTime = returnDateTime;
                } else {
                    // 中间天：全天
                    dayStartTime = currentDate.atTime(0, 0, 0);
                    dayEndTime = currentDate.atTime(23, 59, 59);
                }

                // 确保结束时间不超过returnDateTime
                if (dayEndTime.isAfter(returnDateTime)) {
                    dayEndTime = returnDateTime;
                }

                // 如果开始时间 >= 结束时间，跳过
                if (!dayStartTime.isBefore(dayEndTime)) {
                    currentDate = currentDate.plusDays(1);
                    continue;
                }

                // 调用API获取当天里程
                AppHistoricalDataRequest dayRequest = new AppHistoricalDataRequest();
                dayRequest.setPlate(licensePlate);
                dayRequest.setStartTime(dayStartTime.format(FORMATTER));
                dayRequest.setEndTime(dayEndTime.format(FORMATTER));

                BigDecimal dayMileage = BigDecimal.ZERO;
                try {
                    CommonResponse<AppHistoricalDataResponse> dayResponse = appHistoricalDataStrategy.invoke(dayRequest);
                    Map<String, Object> dayResult = processHistoryResponse(dayResponse);
                    dayMileage = (BigDecimal) dayResult.get("totalMileage");
                } catch (Exception e) {
                    log.warn("调用历史轨迹API失败，订单ID: {}, 日期: {}, 错误: {}", orderId, currentDate, e.getMessage());
                }

                // 累计里程
                if (dayMileage.compareTo(BigDecimal.ZERO) > 0) {
                    totalMileage = totalMileage.add(dayMileage);
                    // 写入driver_vehicle_order_event_detail表
                    saveOrderEventDetail(order, dayStartTime, dayEndTime, dayMileage, currentDate);
                }

                // 准备下一次分割
                currentDate = currentDate.plusDays(1);
            }

            // 直接用Mapper查询event_detail表的SUM更新里程
            BigDecimal actualMileage = driverVehicleOrderEventDetailMapper.selectSumMileageByOrderId(orderId);

            if (actualMileage != null && actualMileage.compareTo(BigDecimal.ZERO) > 0) {
                DriverVehicleOrder updateOrder = new DriverVehicleOrder();
                updateOrder.setId(orderId);
                updateOrder.setDrivingMileage(actualMileage);
                updateOrder.setMileMeterTotal(actualMileage);
                updateOrder.setUpdateTime(LocalDateTime.now());
                orderService.updateById(updateOrder);
                log.info("直接更新订单里程，订单ID: {}, 里程: {} km", orderId, actualMileage);
            }

            // 如果已结单，更新结算状态
            if (order.getActualReturnTime() != null && !order.getActualReturnTime().isEmpty()) {
                DriverVehicleOrder updateOrder = new DriverVehicleOrder();
                updateOrder.setId(orderId);
                updateOrder.setDailySettleStatus(1);
                updateOrder.setUpdateTime(LocalDateTime.now());
                orderService.updateById(updateOrder);
                log.info("订单ID: {} 已结单，更新dailySettleStatus=1", orderId);
            }

            log.info("处理完成，车牌号: {}, 累计里程: {} km", licensePlate, totalMileage);
        } catch (Exception e) {
            log.error("调用历史轨迹API失败，订单ID: {}, 错误: {}", orderId, e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 处理历史轨迹API响应，返回累计里程和最大GPS时间
     */
    private Map<String, Object> processHistoryResponse(CommonResponse<AppHistoricalDataResponse> historyResponse) {
        BigDecimal totalMileage = BigDecimal.ZERO;
        String maxGpsTime = null;

        if (historyResponse != null && historyResponse.getData() != null
                && historyResponse.getData().getResultMessage() != null
                && historyResponse.getData().getResultMessage().getData() != null) {

            List<AppHistoricalDataResponse.TripData> tripDataList = historyResponse.getData().getResultMessage().getData();

            for (AppHistoricalDataResponse.TripData tripData : tripDataList) {
                try {
                    if (tripData.getD_km() != null && !tripData.getD_km().isEmpty()) {
                        totalMileage = totalMileage.add(BigDecimal.valueOf(Double.parseDouble(tripData.getD_km())));
                    }

                    if (tripData.getPath() != null && !tripData.getPath().isEmpty()) {
                        for (AppHistoricalDataResponse.PathPoint pathPoint : tripData.getPath()) {
                            if (pathPoint.getCurrentDateTime() != null && (maxGpsTime == null || pathPoint.getCurrentDateTime().compareTo(maxGpsTime) > 0)) {
                                maxGpsTime = pathPoint.getCurrentDateTime();
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("处理行程数据失败: {}", e.getMessage());
                }
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("totalMileage", totalMileage);
        result.put("maxGpsTime", maxGpsTime);
        return result;
    }

    /**
     * 解析ID列表
     */
    private List<Long> parseIds(JsonNode node) {
        if (node == null) {
            return null;
        }
        List<Long> ids = new ArrayList<>();
        if (node.isArray()) {
            for (JsonNode idNode : node) {
                ids.add(idNode.asLong());
            }
        } else if (node.isTextual()) {
            String text = node.asText();
            if (text != null && !text.isEmpty()) {
                for (String s : text.split(",")) {
                    try {
                        ids.add(Long.parseLong(s.trim()));
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        return ids.isEmpty() ? null : ids;
    }

    /**
     * 获取文本值
     */
    private String getTextValue(JsonNode node, String fieldName) {
        if (node == null || node.get(fieldName) == null) {
            return null;
        }
        String value = node.get(fieldName).asText();
        return value != null && !value.isEmpty() ? value : null;
    }

    @Override
    public String getTaskType() {
        return "BJB_VEHICLE_HISTORY";
    }

    /**
     * 获取BJB_VEHICLE_HISTORY任务的开始时间
     * 优先使用lastSplitTime，如果没有则使用actualPickupTime
     */
    private LocalDateTime getStartTimeForHistory(OrderWithVehicleInfo order) {
        String lastSplitTime = order.getLastSplitTime();
        if (lastSplitTime != null && !lastSplitTime.isEmpty()) {
            return LocalDateTime.parse(lastSplitTime, DB_FORMATTER);
        }
        // 使用actualPickupTime
        String pickupTime = order.getActualPickupTime();
        if (pickupTime != null && !pickupTime.isEmpty()) {
            return LocalDateTime.parse(pickupTime, DB_FORMATTER);
        }
        return null;
    }

    /**
     * 写入driver_vehicle_order_event_detail表
     */
    private void saveOrderEventDetail(OrderWithVehicleInfo order, LocalDateTime startTime, LocalDateTime endTime, BigDecimal mileage, LocalDate splitDate) {
        try {
            // 检查是否已存在记录
            DriverVehicleOrderEventDetail existing = driverVehicleOrderEventDetailService.lambdaQuery()
                    .eq(DriverVehicleOrderEventDetail::getOriginalOrderId, order.getOrderId())
                    .eq(DriverVehicleOrderEventDetail::getSplitDate, splitDate)
                    .one();
            if (existing != null) {
                log.info("订单 {} 日期 {} 已存在分割记录，跳过", order.getOrderId(), splitDate);
                return;
            }

            // 查询订单获取driverId
            DriverVehicleOrder driverOrder = orderService.getById(order.getOrderId());
            if (driverOrder == null) {
                log.error("订单不存在，订单ID: {}", order.getOrderId());
                return;
            }
            Long driverId = driverOrder.getDriverId();

            DriverVehicleOrderEventDetail detail = new DriverVehicleOrderEventDetail();
            detail.setOriginalOrderId(order.getOrderId());
            detail.setDriverId(driverId);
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
            detail.setIsTruncate(0); // 打下班卡，不是截断
            detail.setPosSettleStatus(0);
            detail.setDailySettleStatus(1);  // 已结算公里数
            detail.setCreateTime(LocalDateTime.now());
            detail.setUpdateTime(LocalDateTime.now());

            driverVehicleOrderEventDetailService.save(detail);
            log.info("BJB写入driver_vehicle_order_event_detail成功，订单ID: {}, 日期: {}, 里程: {}",
                    order.getOrderId(), splitDate, mileage);
        } catch (Exception e) {
            log.error("写入driver_vehicle_order_event_detail失败，订单ID: {}, 错误: {}", order.getOrderId(), e.getMessage(), e);
        }
    }
}