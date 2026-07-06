package com.dr.driver.service.schedule.executor;

import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.clients.iots.model.request.IoTSBusinessDetailRequest;
import com.dr.driver.common.clients.iots.model.response.IoTSBusinessDetailResponse;
import com.dr.driver.common.clients.iots.strategy.IoTSBusinessDetailStrategy;
import com.dr.driver.service.entity.*;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.schedule.util.TokenUtil;
import com.dr.driver.service.entity.DriverVehicleOrder;
import com.dr.driver.service.service.DriverVehicleOrderDetailService;
import com.dr.driver.service.service.DriverVehicleOrderEventDetailService;
import com.dr.driver.service.service.DriverVehicleOrderService;
import com.dr.driver.service.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * BJB商业详情定时任务执行器
 * 用于定时调用BjbBusinessDetailStrategy的API
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BjbBusinessDetailTaskExecutor implements TaskExecutor {

    private final OrderService orderService;
    private final DriverVehicleOrderDetailService driverVehicleOrderDetailService;
    private final DriverVehicleOrderEventDetailService driverVehicleOrderEventDetailService;
    private final DriverVehicleOrderService driverVehicleOrderService;
    private final IoTSBusinessDetailStrategy ioTSBusinessDetailStrategy;
    private final TokenUtil tokenUtil;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        StringBuilder errorMessage = new StringBuilder();

        try {
            // 1. 查询order_status为1的订单及其车辆信息（使用连表查询）
            List<OrderWithVehicleInfo> orders = orderService.getAllRentingOrdersWithVehicleInfo();

            log.info("查询到order_status为1的订单数量: {}", orders.size());

            if (orders.isEmpty()) {
                return TaskResult.success("没有需要处理的订单", null, null, System.currentTimeMillis() - startTime);
            }

            // 2. 创建线程池，根据订单数量动态调整线程数
            int threadCount = Math.min(orders.size(), 10); // 最多10个线程
            ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
            CountDownLatch latch = new CountDownLatch(orders.size());

            // 3. 遍历订单，提交到线程池处理
            for (OrderWithVehicleInfo order : orders) {
                executorService.submit(() -> {
                    try {
                        Long orderId = order.getOrderId();
                        Long vehicleId = order.getVehicleId();
                        String licensePlate = order.getLicensePlate();

                        if (licensePlate == null) {
                            log.error("车辆车牌号为空，订单ID: {}, 车辆ID: {}", orderId, vehicleId);
                            failCount.incrementAndGet();
                            return;
                        }

                        log.debug("处理订单，订单ID: {}, 车辆ID: {}, 车牌号: {}", orderId, vehicleId, licensePlate);

                        // 3.1 获取token
                        String token = tokenUtil.getBjbToken();

                        if (token == null) {
                            log.error("获取token失败，订单ID: {}", orderId);
                            failCount.incrementAndGet();
                            return;
                        }

                        // 3.2 调用IoTS BusinessDetail API
                        IoTSBusinessDetailRequest businessRequest = new IoTSBusinessDetailRequest();
                        businessRequest.setAccessToken(token);

                        // 确定开始时间：如果lastSplitTime不为空则用lastSplitTime，否则用actualPickupTime
                        String beginTime;
                        if (order.getLastSplitTime() != null && !order.getLastSplitTime().isEmpty()) {
                            beginTime = order.getLastSplitTime();
                            log.debug("使用lastSplitTime作为开始时间，订单编号: {}, 时间: {}", order.getOrderNo(), beginTime);
                        } else {
                            // 使用actualPickupTime
                            beginTime = order.getActualPickupTime();
                            log.debug("使用actualPickupTime作为开始时间，订单编号: {}, 时间: {}", order.getOrderNo(), beginTime);
                        }

                        businessRequest.setBeginTime(beginTime);
                        businessRequest.setEndTime(order.getActualReturnTime());
                        businessRequest.setVehPlate(licensePlate);

                        // 根据订单信息设置其他参数
                        CommonResponse<IoTSBusinessDetailResponse> businessResponse = ioTSBusinessDetailStrategy.invoke(businessRequest);

                        // 3.3 处理API返回的数据，保存到DriverVehicleOrderDetail表
                        if (businessResponse != null && businessResponse.getData() != null && businessResponse.getData().getRecords() != null) {
                            List<IoTSBusinessDetailResponse.BusinessRecord> records = businessResponse.getData().getRecords();
                            String maxEndtime = null;
                            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

                            for (IoTSBusinessDetailResponse.BusinessRecord record : records) {
                                try {
                                    DriverVehicleOrderDetail orderDetail = new DriverVehicleOrderDetail();
                                    orderDetail.setOrderNo(order.getOrderNo());
                                    orderDetail.setTenantNo(record.getTenantNo());
                                    orderDetail.setCompanyName(record.getCompanyName());
                                    orderDetail.setVehNum(record.getVehNum());
                                    orderDetail.setDriverName(record.getDriverName());

                                    // 解析时间
                                    if (record.getBegintime() != null) {
                                        orderDetail.setBeginTime(LocalDateTime.parse(record.getBegintime(), formatter));
                                    }
                                    if (record.getEndtime() != null) {
                                        orderDetail.setEndTime(LocalDateTime.parse(record.getEndtime(), formatter));

                                        // 计算最大的Endtime时间
                                        if (maxEndtime == null || record.getEndtime().compareTo(maxEndtime) > 0) {
                                            maxEndtime = record.getEndtime();
                                        }
                                    }

                                    // 设置其他字段
                                    orderDetail.setMileMeter(record.getMileMeter() != null ? record.getMileMeter() : BigDecimal.ZERO);
                                    orderDetail.setEmptyMilemeter(record.getEmptymilemeter() != null ? record.getEmptymilemeter() : BigDecimal.ZERO);
                                    orderDetail.setTotalMileage(record.getTotalMileage() != null ? record.getTotalMileage() : BigDecimal.ZERO);
                                    orderDetail.setWaitTime(record.getWaittime() != null ? record.getWaittime() : 0);
                                    orderDetail.setMoney(record.getMoney() != null ? record.getMoney() : BigDecimal.ZERO);
                                    orderDetail.setCardId(record.getCardid());
                                    orderDetail.setOriginalMoney(record.getOriginalmoney() != null ? record.getOriginalmoney() : BigDecimal.ZERO);
                                    orderDetail.setOverSumMoney(record.getOverSummoney() != null ? record.getOverSummoney() : BigDecimal.ZERO);
                                    orderDetail.setEvaluation(record.getEvaluation());
                                    orderDetail.setAdditionMoney(record.getAdditionMoney() != null ? record.getAdditionMoney() : BigDecimal.ZERO);
                                    orderDetail.setBeginAddress(record.getBeginAddress());
                                    orderDetail.setEndAddress(record.getEndAddress());

                                    // 转换Double为BigDecimal
                                    orderDetail.setBeginLatitude(record.getBeginLatitude() != null ? BigDecimal.valueOf(record.getBeginLatitude()) : BigDecimal.ZERO);
                                    orderDetail.setBeginLongitude(record.getBeginLongitude() != null ? BigDecimal.valueOf(record.getBeginLongitude()) : BigDecimal.ZERO);
                                    orderDetail.setEndLatitude(record.getEndLatitude() != null ? BigDecimal.valueOf(record.getEndLatitude()) : BigDecimal.ZERO);
                                    orderDetail.setEndLongitude(record.getEndLongitude() != null ? BigDecimal.valueOf(record.getEndLongitude()) : BigDecimal.ZERO);

                                    // 保存到数据库
                                    driverVehicleOrderDetailService.save(orderDetail);
                                    log.debug("保存营运明细成功，订单ID: {}, 车牌号: {}", orderId, record.getVehNum());
                                } catch (Exception e) {
                                    log.error("保存营运明细失败，订单ID: {}, 错误: {}", orderId, e.getMessage(), e);
                                }
                            }
                            // 3.5 计算里程数和金额总和并更新到DriverVehicleOrder表
                            if (!records.isEmpty()) {
                                BigDecimal totalMileMeter = BigDecimal.ZERO;
                                BigDecimal totalEmptyMilemeter = BigDecimal.ZERO;
                                BigDecimal totalTotalMileage = BigDecimal.ZERO;
                                BigDecimal totalMoney = BigDecimal.ZERO;

                                // 累加所有记录的里程数和金额
                                for (IoTSBusinessDetailResponse.BusinessRecord record : records) {
                                    totalMileMeter = totalMileMeter.add(record.getMileMeter() != null ? record.getMileMeter() : BigDecimal.ZERO);
                                    totalEmptyMilemeter = totalEmptyMilemeter.add(record.getEmptymilemeter() != null ? record.getEmptymilemeter() : BigDecimal.ZERO);
                                    totalTotalMileage = totalTotalMileage.add(record.getTotalMileage() != null ? record.getTotalMileage() : BigDecimal.ZERO);
                                    totalMoney = totalMoney.add(record.getMoney() != null ? record.getMoney() : BigDecimal.ZERO);
                                }

                                // 查询并更新DriverVehicleOrder表
                                DriverVehicleOrder driverVehicleOrder = orderService.lambdaQuery()
                                        .eq(DriverVehicleOrder::getOrderNo, order.getOrderNo())
                                        .one();

                                if (driverVehicleOrder != null) {
                                    // 累加更新里程数字段
                                    BigDecimal oldMileMeterTotal = driverVehicleOrder.getMileMeterTotal() != null ? driverVehicleOrder.getMileMeterTotal() : BigDecimal.ZERO;
                                    BigDecimal oldEmptyMilemeterTotal = driverVehicleOrder.getEmptyMilemeterTotal() != null ? driverVehicleOrder.getEmptyMilemeterTotal() : BigDecimal.ZERO;
                                    BigDecimal oldDrivingMileage = driverVehicleOrder.getDrivingMileage() != null ? driverVehicleOrder.getDrivingMileage() : BigDecimal.ZERO;
                                    BigDecimal oldPosMoneyTotal = driverVehicleOrder.getPosMoneyTotal() != null ? driverVehicleOrder.getPosMoneyTotal() : BigDecimal.ZERO;

                                    // 计算新的里程数和金额
                                    BigDecimal newMileMeterTotal = oldMileMeterTotal.add(totalMileMeter);
                                    BigDecimal newEmptyMilemeterTotal = oldEmptyMilemeterTotal.add(totalEmptyMilemeter);
                                    BigDecimal newDrivingMileage = oldDrivingMileage.add(totalTotalMileage);
                                    BigDecimal newPosMoneyTotal = oldPosMoneyTotal.add(totalMoney);

                                    // 更新里程数和金额字段
                                    driverVehicleOrder.setMileMeterTotal(newMileMeterTotal);
                                    driverVehicleOrder.setEmptyMilemeterTotal(newEmptyMilemeterTotal);
                                    driverVehicleOrder.setDrivingMileage(newDrivingMileage);
                                    driverVehicleOrder.setPosMoneyTotal(newPosMoneyTotal);
                                    driverVehicleOrder.setUpdateTime(LocalDateTime.now());

                                    // 保存更新
                                    orderService.updateById(driverVehicleOrder);
                                    log.debug("累加更新订单里程数和金额成功，订单编号: {}, 原营运里程: {}, 原空车里程: {}, 原行驶里程: {}, 原POS金额: {}, 新增营运里程: {}, 新增空车里程: {}, 新增行驶里程: {}, 新增金额: {}, 新营运里程: {}, 新空车里程: {}, 新行驶里程: {}, 新POS金额: {}",
                                            order.getOrderNo(), oldMileMeterTotal, oldEmptyMilemeterTotal, oldDrivingMileage, oldPosMoneyTotal,
                                            totalMileMeter, totalEmptyMilemeter, totalTotalMileage, totalMoney,
                                            newMileMeterTotal, newEmptyMilemeterTotal, newDrivingMileage, newPosMoneyTotal);
                                } else {
                                    log.error("未找到订单记录，无法更新里程数和金额，订单编号: {}", order.getOrderNo());
                                }

                                // 3.5.1 写入driver_vehicle_order_event_detail表
                                try {
                                    // POS数据由POS_SETTLE任务获取并累加，此处不再处理
                                    BigDecimal posAmount = BigDecimal.ZERO;
                                    int posCount = 0;
                                    BigDecimal cashAmount = BigDecimal.ZERO;
                                    int cashCount = 0;
                                    // for (IoTSBusinessDetailResponse.BusinessRecord record : records) {
                                    //     if (record.getMoney() != null && record.getMoney().compareTo(BigDecimal.ZERO) > 0) {
                                    //         posAmount = posAmount.add(record.getMoney());
                                    //         posCount++;
                                    //     }
                                    //     if (record.getOriginalmoney() != null && record.getOriginalmoney().compareTo(BigDecimal.ZERO) > 0) {
                                    //         cashAmount = cashAmount.add(record.getOriginalmoney());
                                    //         cashCount++;
                                    //     }
                                    // }

                                    // 解析开始时间和结束时间
                                    LocalDateTime splitStartTime = LocalDateTime.parse(beginTime, formatter);
                                    LocalDateTime splitEndTime = LocalDateTime.parse(order.getActualReturnTime(), formatter);
                                    LocalDate splitDate = splitEndTime.toLocalDate();

                                    DriverVehicleOrderEventDetail eventDetail = new DriverVehicleOrderEventDetail();
                                    eventDetail.setOriginalOrderId(order.getOrderId());
                                    eventDetail.setDriverId(driverVehicleOrder.getDriverId());
                                    eventDetail.setVehicleId(order.getVehicleId());
                                    eventDetail.setSplitDate(splitDate);
                                    eventDetail.setStartTime(splitStartTime);
                                    eventDetail.setEndTime(splitEndTime);
                                    eventDetail.setSplitMileage(totalTotalMileage);
                                    eventDetail.setPosAmount(posAmount);
                                    eventDetail.setPosCount(posCount);
                                    eventDetail.setCashAmount(cashAmount);
                                    eventDetail.setCashCount(cashCount);
                                    eventDetail.setRwbAmount(BigDecimal.ZERO);
                                    eventDetail.setIsTruncate(0);
                                    eventDetail.setPosSettleStatus(0);
                                    eventDetail.setDailySettleStatus(1); // 公里数已结算（已调用第三方接口获取里程）
                                    eventDetail.setCreateTime(LocalDateTime.now());
                                    eventDetail.setUpdateTime(LocalDateTime.now());

                                    driverVehicleOrderEventDetailService.save(eventDetail);

                                    // POS和现金数据由POS_SETTLE任务累加，此处不再处理
                                    // DriverVehicleOrder updateOrder = new DriverVehicleOrder();
                                    // updateOrder.setId(order.getOrderId());
                                    // driverVehicleOrderService.updateById(updateOrder);

                                    log.info("BJB任务写入driver_vehicle_order_event_detail成功，订单ID: {}, 日期: {}, 里程: {}",
                                            order.getOrderId(), splitDate, totalTotalMileage);
                                } catch (Exception e) {
                                    log.error("写入driver_vehicle_order_event_detail失败，订单ID: {}, 错误: {}", order.getOrderId(), e.getMessage(), e);
                                }
                            }
                        }
                        successCount.incrementAndGet();

                    } catch (Exception e) {
                        log.error("处理订单失败，订单ID: {}, 错误: {}", order.getOrderId(), e.getMessage(), e);
                        failCount.incrementAndGet();
                        synchronized (errorMessage) {
                            if (errorMessage.length() == 0) {
                                errorMessage.append(e.getMessage());
                            }
                        }
                    } finally {
                        latch.countDown();
                    }
                });
            }

            // 4. 等待所有线程完成，设置超时时间
            boolean completed = latch.await(5, TimeUnit.MINUTES);
            if (!completed) {
                log.warn("任务执行超时，部分订单可能未处理完成");
            }

            // 5. 关闭线程池
            executorService.shutdown();
            try {
                if (!executorService.awaitTermination(1, TimeUnit.MINUTES)) {
                    executorService.shutdownNow();
                }
            } catch (InterruptedException e) {
                executorService.shutdownNow();
                Thread.currentThread().interrupt();
            }

            // 6. 构建任务结果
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
            log.error("执行BJB商业详情任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(),
                    null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    @Override
    public String getTaskType() {
        return "BJB_BUSINESS_DETAIL";
    }

}
