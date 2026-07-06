package com.dr.driver.service.schedule.executor;

import com.dr.driver.common.clients.iots.model.request.IoTSAdasAlarmRequest;
import com.dr.driver.common.clients.iots.model.response.IoTSAdasAlarmResponse;
import com.dr.driver.common.clients.iots.strategy.IoTSAdasAlarmStrategy;
import com.dr.driver.common.clients.iots.enums.AlarmTypeEnum;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.service.entity.OrderWithVehicleInfo;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.entity.DriverVehicleOrderAlarmDetail;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.schedule.util.TokenUtil;
import com.dr.driver.service.service.OrderService;
import com.dr.driver.service.service.DriverVehicleOrderAlarmDetailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * ADAS报警定时任务执行器
 * 用于定时调用AdasAlarmStrategy的API
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdasAlarmTaskExecutor implements TaskExecutor {

    private final OrderService orderService;
    private final IoTSAdasAlarmStrategy ioTSAdasAlarmStrategy;
    private final TokenUtil tokenUtil;
    private final DriverVehicleOrderAlarmDetailService driverVehicleOrderAlarmDetailService;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        int successCount = 0;
        int failCount = 0;
        String errorMessage = null;

        try {
            // 1. 查询order_status为1的订单及其车辆信息（使用连表查询）
            List<OrderWithVehicleInfo> orders = orderService.getAllRentingOrdersWithVehicleInfo();

            log.info("查询到order_status为1的订单数量: {}", orders.size());

            // 2. 遍历订单，调用API
            for (OrderWithVehicleInfo order : orders) {
                try {
                    Long orderId = order.getOrderId();
                    Long vehicleId = order.getVehicleId();
                    String licensePlate = order.getLicensePlate();
                    
                    if (licensePlate == null) {
                        log.error("车辆车牌号为空，订单ID: {}, 车辆ID: {}", orderId, vehicleId);
                        failCount++;
                        continue;
                    }
                    
                    log.info("处理订单，订单ID: {}, 车辆ID: {}, 车牌号: {}", orderId, vehicleId, licensePlate);

                    // 2.1 获取token
                    String token = tokenUtil.getBjbToken();

                    if (token == null) {
                        log.error("获取token失败，订单ID: {}", orderId);
                        failCount++;
                        continue;
                    }

                    // 2.2 检查时间格式
                    String beginTime = order.getExpectPickupTime();
                    String endTime = order.getExpectReturnTime();
                    if (beginTime == null || endTime == null) {
                        log.error("时间格式为空，订单ID: {}, beginTime: {}, endTime: {}", orderId, beginTime, endTime);
                        failCount++;
                        continue;
                    }

                    // 2.3 调用IoTS AdasAlarm API
                    IoTSAdasAlarmRequest alarmRequest = new IoTSAdasAlarmRequest();
                    alarmRequest.setAccessToken(token);
                    alarmRequest.setBeginTime(beginTime); // 设置开始时间
                    alarmRequest.setEndTime(endTime); // 设置结束时间
                    alarmRequest.setVehPlate(licensePlate); // 使用车牌号作为车辆编号

                    log.info("调用IoTS AdasAlarm API，订单ID: {}, 参数: {}", orderId, alarmRequest);
                    CommonResponse<IoTSAdasAlarmResponse> alarmResponse = ioTSAdasAlarmStrategy.invoke(alarmRequest);
                    
                    if (alarmResponse == null) {
                        log.error("API响应为空，订单ID: {}", orderId);
                        failCount++;
                        if (errorMessage == null) {
                            errorMessage = "API响应为空";
                        }
                        continue;
                    }
                    
                    if (alarmResponse.getCode() == 1) {
                        log.info("调用IoTS AdasAlarm API成功，订单ID: {}, 响应: {}", orderId, alarmResponse);

                        // 保存报警数据到数据库
                        if (alarmResponse != null && alarmResponse.getData() != null && alarmResponse.getData().getResultData() != null) {
                            List<IoTSAdasAlarmResponse.AlarmRecord> alarmRecords = alarmResponse.getData().getResultData();
                            List<DriverVehicleOrderAlarmDetail> driverVehicleOrderAlarmDetails = new ArrayList<>();

                            for (IoTSAdasAlarmResponse.AlarmRecord record : alarmRecords) {
                                DriverVehicleOrderAlarmDetail alarm = new DriverVehicleOrderAlarmDetail();
                                alarm.setOrderId(order.getOrderId());
                                alarm.setPlatAlarmCode(record.getPlatAlarmCode());
                                alarm.setVehNum(record.getVehNum());
                                alarm.setAlarmType(record.getAlarmType());
                                alarm.setAlarmTypeName(record.getAlarmTypeName());
                                
                                // 转换报警时间（支持ISO格式和普通格式）
                                if (record.getAlarmTime() != null) {
                                    try {
                                        String alarmTimeStr = record.getAlarmTime().replace("T", " ");
                                        LocalDateTime alarmTime = LocalDateTime.parse(alarmTimeStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                                        alarm.setAlarmTime(alarmTime);
                                    } catch (Exception e) {
                                        log.error("解析报警时间失败: {}", record.getAlarmTime(), e);
                                    }
                                }
                                
                                alarm.setLatitude(record.getLatitude());
                                alarm.setLongitude(record.getLongitude());
                                alarm.setSpeed(record.getSpeed());
                                alarm.setAngle(record.getAngle());
                                
                                // 转换报警附件
                                if (record.getAlarmFiles() != null) {
                                    List<DriverVehicleOrderAlarmDetail.AlarmFile> alarmFiles = new ArrayList<>();
                                    for (IoTSAdasAlarmResponse.AlarmFile file : record.getAlarmFiles()) {
                                        DriverVehicleOrderAlarmDetail.AlarmFile alarmFile = new DriverVehicleOrderAlarmDetail.AlarmFile();
                                        alarmFile.setDataType(file.getDataType());
                                        alarmFile.setRelativePath(file.getRelativePath());
                                        alarmFile.setFileName(file.getFileName());
                                        alarmFile.setUrl(file.getUrl());
                                        alarmFile.setPlatAlarmCode(file.getPlatAlarmCode());
                                        alarmFile.setFtpServiceAPI(file.getFtpServiceAPI());
                                        alarmFiles.add(alarmFile);
                                    }
                                    alarm.setAlarmFiles(alarmFiles);
                                }
                                
                                alarm.setCreateTime(LocalDateTime.now());
                                alarm.setUpdateTime(LocalDateTime.now());
                                driverVehicleOrderAlarmDetails.add(alarm);
                            }
                            
                            // 批量保存报警记录
                            if (!driverVehicleOrderAlarmDetails.isEmpty()) {
                                boolean saved = driverVehicleOrderAlarmDetailService.saveBatchAlarms(driverVehicleOrderAlarmDetails);
                                if (saved) {
                                    log.info("保存报警记录成功，数量: {}", driverVehicleOrderAlarmDetails.size());

                                    // 检查是否有安全驾驶违规（超速、抽烟、玩手机），有则更新订单状态
                                    boolean hasSafeDrivingViolation = driverVehicleOrderAlarmDetails.stream()
                                            .anyMatch(alarm -> {
                                                String alarmTypeName = alarm.getAlarmTypeName();
                                                return alarmTypeName != null && (
                                                        alarmTypeName.equals(AlarmTypeEnum.SPEED_VIOLATION.getName()) ||
                                                        alarmTypeName.equals(AlarmTypeEnum.SMOKING.getName()) ||
                                                        alarmTypeName.equals(AlarmTypeEnum.PHONE_IN_HAND.getName())
                                                );
                                            });

                                    if (hasSafeDrivingViolation) {
                                        orderService.updateHasViolation(orderId, 1);
                                        log.info("订单 {} 有安全驾驶违规，更新hasViolation=1", orderId);
                                    }
                                } else {
                                    log.error("保存报警记录失败，数量: {}", driverVehicleOrderAlarmDetails.size());
                                    failCount++;
                                    if (errorMessage == null) {
                                        errorMessage = "保存报警记录失败";
                                    }
                                }
                            }
                        }
                        
                        successCount++;
                    } else {
                        log.error("调用AdasAlarmStrategy API失败，订单ID: {}, 响应: {}", orderId, alarmResponse);
                        failCount++;
                        if (errorMessage == null) {
                            errorMessage = alarmResponse.getMsg();
                        }
                    }

                } catch (Exception e) {
                    log.error("处理订单失败，订单ID: {}, 错误: {}", order.getOrderId(), e.getMessage(), e);
                    failCount++;
                    if (errorMessage == null) {
                        errorMessage = e.getMessage();
                    }
                }
            }

            // 3. 构建任务结果
            if (failCount > 0) {
                return TaskResult.failure("部分订单处理失败，成功: " + successCount + ", 失败: " + failCount + ", 错误: " + errorMessage, 
                        null, null, System.currentTimeMillis() - startTime, null);
            } else {
                return TaskResult.success("所有订单处理成功，数量: " + successCount, 
                        null, null, System.currentTimeMillis() - startTime);
            }

        } catch (Exception e) {
            log.error("执行ADAS报警任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(), 
                    null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    @Override
    public String getTaskType() {
        return "ADAS_ALARM";
    }

}
