package com.dr.driver.service.schedule.executor;

import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.clients.dragonrisehk.model.request.AppHistoricalDataRequest;
import com.dr.driver.common.clients.dragonrisehk.model.response.AppHistoricalDataResponse;
import com.dr.driver.common.clients.dragonrisehk.strategy.AppHistoricalDataStrategy;
import com.dr.driver.common.clients.iots.model.request.IoTSAdasAlarmRequest;
import com.dr.driver.common.clients.iots.model.response.IoTSAdasAlarmResponse;
import com.dr.driver.common.clients.iots.model.request.IoTSVehicleInfoRequest;
import com.dr.driver.common.clients.iots.model.response.IoTSVehicleInfoResponse;
import com.dr.driver.common.clients.iots.strategy.IoTSAdasAlarmStrategy;
import com.dr.driver.common.clients.iots.strategy.IoTSVehicleInfoStrategy;
import com.dr.driver.common.clients.iots.enums.AlarmTypeEnum;
import com.dr.driver.common.common.constant.RedisKeyConstant;
import com.dr.driver.service.schedule.util.TokenUtil;
import com.dr.driver.service.entity.DriverVehicleOrder;
import com.dr.driver.service.entity.DriverVehicleOrderAlarmDetail;
import com.dr.driver.service.entity.OrderWithVehicleInfo;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.DriverVehicleOrderAlarmDetailService;
import com.dr.driver.service.service.OrderService;
import com.dr.driver.service.service.SysDictService;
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
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 日常结算定时任务执行器（公里数+超速+警报）
 *
 * 功能：
 * 1. 公里数：调用AppHistoricalData接口获取d_km
 * 2. 超速：调用IoTS/ReadVehicleInfo接口获取Velocity，超过阈值记录超速
 * 3. 警报：调用IoTSAdasAlarm接口获取急煞/急弯等报警
 *
 * 特点：
 * - 共用dailySettleStatus状态字段
 * - 使用Redis记录每个订单的处理时间，实现增量获取
 * - 支持手动运行参数：driverIds/vids/startTime/endTime
 * - 多线程并行处理提升性能
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VehicleTripEventTaskExecutor implements TaskExecutor {

    private final OrderService orderService;
    private final AppHistoricalDataStrategy appHistoricalDataStrategy;
    private final IoTSVehicleInfoStrategy ioTSVehicleInfoStrategy;
    private final IoTSAdasAlarmStrategy ioTSAdasAlarmStrategy;
    private final TokenUtil tokenUtil;
    private final RedisTemplate<String, String> redisTemplate;
    private final DriverVehicleOrderAlarmDetailService driverVehicleOrderAlarmDetailService;
    private final SysDictService sysDictService;
    private final Executor taskExecutor;

    // 时间格式
    private final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final DateTimeFormatter DB_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // 字典编码-超速阈值
    private static final String DICT_SPEED_THRESHOLD = "speed_threshold";

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        // 解析手动参数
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

        // 查询订单
        List<OrderWithVehicleInfo> orders;
        if (startTimeParam != null && !startTimeParam.isEmpty() && endTimeParam != null && !endTimeParam.isEmpty()) {
            orders = orderService.getOrdersByConditions(driverIds, vids, startTimeParam, endTimeParam);
        } else {
            // 查询已结单但未结算的订单（actual_return_time不为空且daily_settle_status为0或null）
            orders = orderService.getUnsettledOrdersWithVehicleInfo();
        }

        log.info("日常结算任务，查询订单数量: {}", orders.size());
        if (orders.isEmpty()) {
            return TaskResult.success("没有需要处理的订单", null, null, System.currentTimeMillis() - startTime);
        }

        // 使用全局线程池处理
        CountDownLatch latch = new CountDownLatch(orders.size());

        for (OrderWithVehicleInfo order : orders) {
            taskExecutor.execute(() -> {
                try {
                    boolean result = processOrder(order);
                    if (result) {
                        successCount.incrementAndGet();
                    } else {
                        failCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    log.error("处理订单失败: {}, 错误: {}", order.getOrderId(), e.getMessage(), e);
                    failCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        // 等待完成
        try {
            latch.await(120, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 全局线程池由Spring管理，不需要手动shutdown

        String msg = String.format("处理完成，成功: %d, 失败: %d", successCount.get(), failCount.get());
        log.info(msg);

        if (failCount.get() > 0) {
            return TaskResult.failure(msg, null, null, System.currentTimeMillis() - startTime, null);
        }
        return TaskResult.success(msg, null, null, System.currentTimeMillis() - startTime);
    }

    /**
     * 处理单个订单：公里数+超速+警报
     */
    private boolean processOrder(OrderWithVehicleInfo order) {
        Long orderId = order.getOrderId();
        String licensePlate = order.getLicensePlate();
        String orderNo = order.getOrderNo();

        if (licensePlate == null) {
            log.error("订单{}，车牌号为空", orderId);
            return false;
        }

        // 获取处理时间范围
        String startTime = getStartTime(order);
        LocalDateTime endTime = LocalDateTime.parse(order.getActualReturnTime());
        String endTimeStr = endTime.format(FORMATTER);

        // 1. 处理公里数
        processMileage(order, licensePlate, startTime, endTimeStr);

        // 2. 处理超速
        processSpeedViolation(order, licensePlate);

        // 3. 处理警报（使用实际时间）
        String actualPickupTime = order.getActualPickupTime();
        String actualReturnTime = order.getActualReturnTime();
        processAlarm(order, licensePlate, actualPickupTime, actualReturnTime);

        // 更新结算状态
        DriverVehicleOrder updateOrder = new DriverVehicleOrder();
        updateOrder.setId(orderId);
        updateOrder.setDailySettleStatus(1);
        updateOrder.setUpdateTime(LocalDateTime.now());
        orderService.updateById(updateOrder);
        log.debug("订单{} 已结单，更新dailySettleStatus=1", orderId);

        return true;
    }

    /**
     * 获取开始时间（从Redis或expectPickupTime）
     */
    private String getStartTime(OrderWithVehicleInfo order) {
        // 使用actualPickupTime作为开始时间
        if (order.getActualPickupTime() != null && !order.getActualPickupTime().isEmpty()) {
            try {
                return order.getActualPickupTime().length() > 16
                        ? order.getActualPickupTime().substring(0, 16)
                        : order.getActualPickupTime();
            } catch (Exception e) {
                log.warn("解析actualPickupTime失败: {}", order.getActualPickupTime());
            }
        }
        return LocalDateTime.now().minusHours(1).format(FORMATTER);
    }

    /**
     * 处理公里数（支持跨天分段调用）
     */
    private void processMileage(OrderWithVehicleInfo order, String licensePlate, String startTime, String endTime) {
        try {
            // 解析为LocalDateTime
            LocalDateTime pickupDateTime = LocalDateTime.parse(startTime, FORMATTER);
            LocalDateTime returnDateTime = LocalDateTime.parse(endTime, FORMATTER);

            // 检查是否跨天
            LocalDate pickupDate = pickupDateTime.toLocalDate();
            LocalDate returnDate = returnDateTime.toLocalDate();

            BigDecimal totalMileage = BigDecimal.ZERO;

            if (pickupDate.equals(returnDate)) {
                // 同一天，直接调用一次
                totalMileage = callHistoricalDataApi(licensePlate, startTime, endTime);
            } else {
                // 跨天，分多次调用
                log.info("订单 {} 时间跨天，{} - {}，分段调用API", order.getOrderNo(), startTime, endTime);

                // 第1段：pickupDateTime到pickupDate 23:59
                LocalDateTime dayEndTime = LocalDateTime.of(pickupDate, LocalTime.of(23, 59));
                BigDecimal mileage1 = callHistoricalDataApi(licensePlate, startTime, dayEndTime.format(FORMATTER));
                totalMileage = totalMileage.add(mileage1);

                // 中间段：pickupDate+1到returnDate-1（整天）
                LocalDate nextDate = pickupDate.plusDays(1);
                while (nextDate.isBefore(returnDate)) {
                    LocalDateTime dayStart = LocalDateTime.of(nextDate, LocalTime.of(0, 0));
                    LocalDateTime dayEnd = LocalDateTime.of(nextDate, LocalTime.of(23, 59));

                    BigDecimal mileageMid = callHistoricalDataApi(licensePlate, dayStart.format(FORMATTER), dayEnd.format(FORMATTER));
                    totalMileage = totalMileage.add(mileageMid);

                    nextDate = nextDate.plusDays(1);
                }

                // 最后一段：returnDate 00:00到returnDateTime
                LocalDateTime dayStartTime = LocalDateTime.of(returnDate, LocalTime.of(0, 0));
                BigDecimal mileage2 = callHistoricalDataApi(licensePlate, dayStartTime.format(FORMATTER), endTime);
                totalMileage = totalMileage.add(mileage2);

                log.info("订单 {} 跨天分段调用完成，累计里程: {} km", order.getOrderNo(), totalMileage);
            }

            if (totalMileage.compareTo(BigDecimal.ZERO) > 0) {
                orderService.updateMileage(order.getOrderId(), totalMileage);
                log.info("订单{} 更新公里数: {} km", order.getOrderId(), totalMileage);
            }
        } catch (Exception e) {
            log.warn("订单{} 获取公里数失败: {}", order.getOrderId(), e.getMessage());
        }
    }

    /**
     * 调用历史轨迹API获取里程
     */
    private BigDecimal callHistoricalDataApi(String licensePlate, String startTime, String endTime) {
        AppHistoricalDataRequest request = new AppHistoricalDataRequest();
        request.setPlate(licensePlate);
        request.setStartTime(startTime);
        request.setEndTime(endTime);

        CommonResponse<AppHistoricalDataResponse> response = appHistoricalDataStrategy.invoke(request);

        BigDecimal totalMileage = BigDecimal.ZERO;
        if (response != null && response.getData() != null
                && response.getData().getResultMessage() != null
                && response.getData().getResultMessage().getData() != null) {

            for (AppHistoricalDataResponse.TripData tripData : response.getData().getResultMessage().getData()) {
                if (tripData.getD_km() != null && !tripData.getD_km().isEmpty()) {
                    totalMileage = totalMileage.add(BigDecimal.valueOf(Double.parseDouble(tripData.getD_km())));
                }
            }
        }
        return totalMileage;
    }

    /**
     * 处理超速
     * 根据CurrentDateTime过滤当天数据，Velocity>=120为超速
     */
    private void processSpeedViolation(OrderWithVehicleInfo order, String licensePlate) {
        try {
            String token = tokenUtil.getBjbToken();
            if (token == null) {
                log.warn("订单{} 获取token失败", order.getOrderId());
                return;
            }

            IoTSVehicleInfoRequest request = new IoTSVehicleInfoRequest();
            request.setAccessToken(token);
            request.setVehPlate(licensePlate);

            CommonResponse<IoTSVehicleInfoResponse> response = ioTSVehicleInfoStrategy.invoke(request);

            if (response != null && response.getData().getResultData() != null
                    && !response.getData().getResultData().isEmpty()) {

                IoTSVehicleInfoResponse.VehicleData vehicleData = response.getData().getResultData().get(0);
                Double velocity = vehicleData.getVelocity();
                String currentDateTime = vehicleData.getCurrentDateTime();

                // 过滤当天数据
                if (currentDateTime != null && currentDateTime.length() >= 10) {
                    String dateStr = currentDateTime.substring(0, 10);
                    String today = LocalDateTime.now().toString().substring(0, 10);

                    // 只有当天数据才检查超速
                    if (dateStr.equals(today) && velocity != null && velocity >= getSpeedThreshold()) {
                        log.info("订单{} 检测到超速: {} km/h, 时间: {}", order.getOrderId(), velocity, currentDateTime);

                        // 保存超速记录
                        DriverVehicleOrderAlarmDetail alarm = new DriverVehicleOrderAlarmDetail();
                        alarm.setOrderId(order.getOrderId());
                        alarm.setPlatAlarmCode("SPEED_" + System.currentTimeMillis());
                        alarm.setVehNum(licensePlate);
                        AlarmTypeEnum alarmTypeEnum = AlarmTypeEnum.SPEED_VIOLATION;
                        alarm.setAlarmType(alarmTypeEnum.getCode()); // 超速
                        alarm.setAlarmTypeName(alarmTypeEnum.getName());
                        alarm.setSpeed(velocity.intValue());
                        alarm.setCreateTime(LocalDateTime.now());
                        alarm.setUpdateTime(LocalDateTime.now());

                        driverVehicleOrderAlarmDetailService.save(alarm);
                        log.info("订单{} 保存超速记录成功", order.getOrderId());
                    }
                }
            }
        } catch (Exception e) {
            log.warn("订单{} 获取超速信息失败: {}", order.getOrderId(), e.getMessage());
        }
    }

    /**
     * 处理警报
     */
    private void processAlarm(OrderWithVehicleInfo order, String licensePlate, String beginTime, String endTime) {
        try {
            String token = tokenUtil.getBjbToken();
            if (token == null) {
                log.warn("订单{} 获取token失败", order.getOrderId());
                return;
            }

            IoTSAdasAlarmRequest request = new IoTSAdasAlarmRequest();
            request.setAccessToken(token);
            request.setBeginTime(beginTime);
            request.setEndTime(endTime);
            request.setVehPlate(licensePlate);

            CommonResponse<IoTSAdasAlarmResponse> response = ioTSAdasAlarmStrategy.invoke(request);

            if (response != null && response.getCode() == 1
                    && response.getData() != null
                    && response.getData().getResultData() != null) {

                List<IoTSAdasAlarmResponse.AlarmRecord> alarmRecords = response.getData().getResultData();
                List<DriverVehicleOrderAlarmDetail> alarms = new ArrayList<>();

                for (IoTSAdasAlarmResponse.AlarmRecord record : alarmRecords) {
                    DriverVehicleOrderAlarmDetail alarm = new DriverVehicleOrderAlarmDetail();
                    alarm.setOrderId(order.getOrderId());
                    alarm.setPlatAlarmCode(record.getPlatAlarmCode());
                    alarm.setVehNum(record.getVehNum());
                    alarm.setAlarmType(record.getAlarmType());
                    alarm.setAlarmTypeName(record.getAlarmTypeName());
                    // 时间解析...
                    alarm.setLatitude(record.getLatitude());
                    alarm.setLongitude(record.getLongitude());
                    alarm.setSpeed(record.getSpeed());
                    alarm.setAngle(record.getAngle());
                    alarm.setCreateTime(LocalDateTime.now());
                    alarm.setUpdateTime(LocalDateTime.now());
                    alarms.add(alarm);
                }

                if (!alarms.isEmpty()) {
                    driverVehicleOrderAlarmDetailService.saveBatchAlarms(alarms);

                    // 检查安全驾驶违规（超速、抽烟、玩手机）
                    boolean hasViolation = alarms.stream()
                            .anyMatch(a -> {
                                String typeName = a.getAlarmTypeName();
                                return typeName != null && (
                                        typeName.equals(AlarmTypeEnum.SMOKING.getName()) ||
                                        typeName.equals(AlarmTypeEnum.PHONE_IN_HAND.getName())
                                );
                            });

                    if (hasViolation) {
                        orderService.updateHasViolation(order.getOrderId(), 1);
                        log.info("订单{} 检测到安全驾驶违规", order.getOrderId());
                    }

                    log.info("订单{} 保存警报记录: {} 条", order.getOrderId(), alarms.size());
                }
            }
        } catch (Exception e) {
            log.warn("订单{} 获取警报失败: {}", order.getOrderId(), e.getMessage());
        }
    }

    /**
     * 解析ID列表
     */
    private List<Long> parseIds(JsonNode node) {
        if (node == null) return null;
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
        if (node == null || node.get(fieldName) == null) return null;
        String value = node.get(fieldName).asText();
        return value != null && !value.isEmpty() ? value : null;
    }

    /**
     * 获取超速阈值（从字典读取，默认120）
     */
    private double getSpeedThreshold() {
        try {
            String value = sysDictService.getDictValue(DICT_SPEED_THRESHOLD);
            if (value != null && !value.isEmpty()) {
                return Double.parseDouble(value);
            }
        } catch (Exception e) {
            log.warn("获取超速阈值失败，使用默认值: {}", e.getMessage());
        }
        return 120.0;
    }

    @Override
    public String getTaskType() {
        return "VEHICLE_TRIP_EVENT";
    }
}