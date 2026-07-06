package com.dr.honqi.service.schedule.executor;

import com.dr.honqi.common.common.dto.response.ViewFileResponse;
import com.dr.honqi.common.common.util.LocalDateTimeUtils;
import com.dr.honqi.common.clients.dragonrisehk.model.request.AppRwaCaptureFaceRequest;
import com.dr.honqi.common.clients.dragonrisehk.model.response.AppRwaCaptureFaceResponse;
import com.dr.honqi.common.clients.dragonrisehk.strategy.AppRwaCaptureFaceStrategy;
import com.dr.honqi.common.clients.CommonResponse;
import com.dr.honqi.service.entity.DriverUser;
import com.dr.honqi.service.entity.DriverVehicleOrder;
import com.dr.honqi.service.entity.SysScheduleTask;
import com.dr.honqi.service.entity.VehicleHonqi;
import com.dr.honqi.service.schedule.TaskExecutor;
import com.dr.honqi.service.schedule.TaskResult;
import com.dr.honqi.service.service.FaceRecognitionService;
import com.dr.honqi.service.service.DriverUserService;
import com.dr.honqi.service.service.DriverRwaFaceComparisonRecordService;
import com.dr.honqi.service.service.VehicleHonqiService;
import com.dr.honqi.service.service.DriverVehicleOrderService;
import com.dr.honqi.service.service.UploadService;
import com.dr.honqi.service.entity.DriverRwaFaceComparisonRecord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.text.SimpleDateFormat;

/**
 * RWA抓拍摄像定时任务执行器
 * 用于定时调用RwaCaptureFaceStrategy的API
 * 并根据抓拍的人脸图片查找对应的用户
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RwaCaptureFaceTaskExecutor implements TaskExecutor {

    private final AppRwaCaptureFaceStrategy appRwaCaptureFaceStrategy;
    private final FaceRecognitionService faceRecognitionService;
    private final DriverUserService driverUserService;
    private final DriverRwaFaceComparisonRecordService faceComparisonRecordService;
    private final VehicleHonqiService vehicleService;
    private final DriverVehicleOrderService driverVehicleOrderService;
    private final UploadService uploadService;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        log.info("========== RwaCaptureFaceTaskExecutor 开始执行 ==========");
        long startTime = System.currentTimeMillis();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        StringBuilder errorMessage = new StringBuilder();

        try {
            // 1. 获取需要抓拍摄像的车辆列表
            List<String> vehicleList = getVehiclesNeedingCapture();

            log.info("查询到需要抓拍摄像的车辆数量: {}", vehicleList.size());

            if (vehicleList.isEmpty()) {
                return TaskResult.success("没有需要抓拍摄像的车辆", null, null, System.currentTimeMillis() - startTime);
            }

            // 2. 创建线程池，根据车辆数量动态调整线程数
            int threadCount = Math.min(vehicleList.size(), 5);
            ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
            CountDownLatch latch = new CountDownLatch(vehicleList.size());

            // 3. 遍历车辆，提交到线程池处理
            for (String vid : vehicleList) {
                executorService.submit(() -> {
                    try {
                        log.debug("处理车辆抓拍摄像，车牌号: {}", vid);

                        // 3.1 构建请求参数
                        AppRwaCaptureFaceRequest captureRequest = new AppRwaCaptureFaceRequest();
                        captureRequest.setPlate(vid);

                        // 3.2 调用App RwaCaptureFace API
                        CommonResponse<AppRwaCaptureFaceResponse> captureResponse = appRwaCaptureFaceStrategy.invoke(captureRequest);

                        // 3.3 处理API返回的数据
                        if (captureResponse != null && captureResponse.getCode() == 1 && captureResponse.getData() != null) {
                            AppRwaCaptureFaceResponse responseData = captureResponse.getData();
                            String imagePath = responseData.getResultMessage().getPath();
                            log.info("车辆抓拍摄像成功，车牌号: {}, 时间: {}, 图片路径: {}",
                                    responseData.getResultMessage().getVid(),
                                    responseData.getResultMessage().getTime_s(),
                                    imagePath);

                            // 3.4 检查图片路径是否为null（代表车辆已停止运行）
                            if (imagePath == null) {
                                log.info("车辆已停止运行，车牌号: {}", vid);
                                // 处理停止车辆的订单
                                handleStoppedVehicleOrder(vid);
                                // 保存停止状态的记录
                                saveStoppedVehicleRecord(responseData);
                            } else if (!imagePath.isEmpty()) {
                                // 3.5 根据抓拍的人脸图片查找对应的用户
                                DriverUser matchedUser = searchUserByFaceImage(imagePath);
                                if (matchedUser != null) {
                                    log.info("抓拍摄像匹配到用户，车牌号: {}, 用户ID: {}, 用户名: {}",
                                            vid, matchedUser.getId(), matchedUser.getUsername());

                                    // 保存匹配结果到数据库
                                    saveCaptureResultWithUser(responseData, matchedUser);
                                } else {
                                    log.warn("抓拍摄像未匹配到用户，车牌号: {}", vid);
                                    saveCaptureResult(responseData);
                                }
                            } else {
                                saveCaptureResult(responseData);
                            }
                        } else {
                            log.error("车辆抓拍摄像失败，车牌号: {}", vid);
                            failCount.incrementAndGet();
                            return;
                        }
                        successCount.incrementAndGet();

                    } catch (Exception e) {
                        log.error("处理车辆抓拍摄像失败，车牌号: {}, 错误: {}", vid, e.getMessage(), e);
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
            boolean completed = latch.await(3, TimeUnit.MINUTES);
            if (!completed) {
                log.warn("任务执行超时，部分车辆抓拍摄像可能未完成");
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
                return TaskResult.failure("部分车辆抓拍摄像失败，成功: " + finalSuccessCount + ", 失败: " + finalFailCount + ", 错误: " + finalErrorMessage,
                        null, null, System.currentTimeMillis() - startTime, null);
            } else {
                return TaskResult.success("所有车辆抓拍摄像成功，数量: " + finalSuccessCount,
                        null, null, System.currentTimeMillis() - startTime);
            }
        } catch (Exception e) {
            log.error("执行RWA抓拍摄像任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(),
                    null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    /**
     * 根据人脸图片URL查找对应的用户
     */
    private DriverUser searchUserByFaceImage(String imagePath) {
        try {
            log.debug("开始根据人脸图片查找用户，图片路径: {}", imagePath);

            // 这里需要下载图片并调用人脸识别服务
            // 由于imagePath是COS URL，需要先下载图片
            byte[] imageBytes = downloadImage(imagePath);
            if (imageBytes == null) {
                log.warn("下载人脸图片失败: {}", imagePath);
                return null;
            }

            // 调用人脸识别服务查找用户
            Map<String, Object> result = faceRecognitionService.recognizeFace(imageBytes);
            if (result != null && (boolean) result.get("success")) {
                String userIdStr = (String) result.get("userId");
                if (userIdStr != null) {
                    Long userId = Long.valueOf(userIdStr);
                    return driverUserService.getById(userId);
                }
            }

            log.warn("未找到匹配的用户，图片路径: {}", imagePath);
            return null;
        } catch (Exception e) {
            log.error("根据人脸图片查找用户失败，图片路径: {}, 错误: {}", imagePath, e.getMessage(), e);
            return null;
        }
    }

    /**
     * 安全地下载人脸图片，解决因请求头污染导致的COS 403问题
     */
    private byte[] downloadImage(String faceUrl) throws IOException {
        log.debug("开始下载人脸图片，原始URL: {}", faceUrl);

        final int maxRetries = 2;

        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            ViewFileResponse response;
            try {
                response = uploadService.viewFile(faceUrl);
            } catch (IOException e) {
                if (attempt >= maxRetries) {
                    throw new IOException("获取临时URL失败", e);
                }
                sleepSeconds(attempt + 1);
                continue;
            }

            if (response == null || !"0".equals(response.getResult()) || response.getUrl() == null) {
                if (attempt >= maxRetries) {
                    throw new IOException("viewFile 返回无效结果");
                }
                sleepSeconds(attempt + 1);
                continue;
            }

            String url = response.getUrl();
            try {
                URI uri = URI.create(url);

                //  创建一个全新的、干净的 RestTemplate 实例
                // 这个实例没有 Spring 上下文的任何污染（如拦截器、父请求头等）
                RestTemplate cleanRestTemplate = new RestTemplate();

                //  使用 HttpEntity.EMPTY 发起请求
                // 这确保了请求不会携带任何自定义 Header，只包含协议必需的 Host 头
                // 完美匹配 COS 签名参数 q-header-list=host
                ResponseEntity<byte[]> entity = cleanRestTemplate.exchange(
                        uri,
                        HttpMethod.GET,
                        HttpEntity.EMPTY,
                        byte[].class
                );

                if (entity.getStatusCode() == HttpStatus.OK && entity.getBody() != null) {
                    return entity.getBody();
                }
                // 非200状态码视为失败
                if (attempt >= maxRetries) {
                    throw new IOException("下载返回非OK状态: " + entity.getStatusCode());
                }
                sleepSeconds(attempt + 1);

            } catch (HttpClientErrorException.Forbidden e) {
                String msg = e.getMessage();
                // 同时捕获 COS 可能返回的几种“时间/签名”相关错误
                if (msg != null && (
                        msg.contains("Request has expired") ||
                                msg.contains("Signature not yet effective") ||
                                (msg.contains("AccessDenied") && msg.contains("expired"))
                )) {
                    if (attempt < maxRetries) {
                        log.warn("临时URL校验失败（可能因请求头不匹配），{}秒后重试... (attempt={})", attempt + 1, attempt + 1);
                        sleepSeconds(attempt + 1);
                        continue;
                    }
                }
                throw new IOException("下载被拒绝: " + e.getMessage(), e);

            } catch (ResourceAccessException e) {
                // 网络层异常：连接超时、DNS失败等
                if (attempt >= maxRetries) {
                    throw new IOException("网络异常（已重试" + maxRetries + "次）", e);
                }
                log.warn("网络异常，{}秒后重试: {}", attempt + 1, e.getMessage());
                sleepSeconds(attempt + 1);

            } catch (Exception e) {
                if (attempt >= maxRetries) {
                    throw new IOException("下载异常（已重试" + maxRetries + "次）", e);
                }
                log.warn("下载异常，{}秒后重试: {}", attempt + 1, e.getMessage());
                sleepSeconds(attempt + 1);
            }
        }

        throw new IOException("下载失败（达到最大重试次数）");
    }

    // 辅助方法：线程安全的休眠
    private void sleepSeconds(int seconds) {
        try {
            Thread.sleep(seconds * 1000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("线程中断", e);
        }
    }

    /**
     * 获取需要抓拍摄像的车辆列表
     * 从vehicle表中查询syncStatus为0的车辆的车牌号
     */
    private List<String> getVehiclesNeedingCapture() {
        List<String> vehicles = new ArrayList<>();
        try {
            log.info("RwaCaptureFaceTaskExecutor - 开始查询需要抓拍摄像的车辆");
            // 查询syncStatus为0的车辆
            List<VehicleHonqi> vehicleList = vehicleService.lambdaQuery()
                    .eq(VehicleHonqi::getSyncStatus, 0)
                    .list();
            log.info("RwaCaptureFaceTaskExecutor - 查询到车辆数量: {}", vehicleList != null ? vehicleList.size() : 0);
            if (vehicleList != null && !vehicleList.isEmpty()) {
                for (VehicleHonqi vehicle : vehicleList) {
                    if (vehicle.getLicensePlate() != null && !vehicle.getLicensePlate().isEmpty()) {
                        vehicles.add(vehicle.getLicensePlate());
                    }
                }
                log.info("从vehicle表查询到 {} 辆syncStatus为0的车", vehicles.size());
            } else {
                log.warn("vehicle表中没有syncStatus为0的车辆数据");
            }
        } catch (Exception e) {
            log.error("从vehicle表查询车辆失败: {}", e.getMessage(), e);
        }
        return vehicles;
    }

    /**
     * 保存抓拍摄像结果到数据库（仅保存抓拍信息）
     */
    private void saveCaptureResult(AppRwaCaptureFaceResponse response) {
        try {
            String vid = response.getResultMessage().getVid();
            DriverRwaFaceComparisonRecord record = new DriverRwaFaceComparisonRecord();
            record.setVid(vid);
            
            // 解析抓拍摄像时间
            String timeStr = response.getResultMessage().getTime_s();
            if (timeStr != null && !timeStr.isEmpty()) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                    record.setCaptureTime(sdf.parse(timeStr));
                } catch (Exception e) {
                    log.warn("解析时间格式失败: {}", timeStr, e);
                    record.setCaptureTime(new java.util.Date());
                }
            } else {
                record.setCaptureTime(new java.util.Date());
            }
            
            record.setMatchStatus(0); // 未匹配
            record.setErrorMessage("未匹配到用户");
            
            faceComparisonRecordService.saveRecord(record);
            log.info("保存抓拍摄像结果成功，车牌号: {}", vid);
            
            // 处理driver_vehicle_order订单（暂停正在运行的订单）
            handleUnmatchedVehicleOrder(vid);
        } catch (Exception e) {
            log.error("保存抓拍摄像结果失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 保存抓拍摄像结果到数据库（包含匹配的用户信息）
     * 如果匹配成功，同时创建driver_vehicle_order订单
     */
    private void saveCaptureResultWithUser(AppRwaCaptureFaceResponse response, DriverUser user) {
        try {
            String vid = response.getResultMessage().getVid();
            DriverRwaFaceComparisonRecord record = new DriverRwaFaceComparisonRecord();
            record.setVid(vid);
            
            // 解析抓拍摄像时间
            String timeStr = response.getResultMessage().getTime_s();
            if (timeStr != null && !timeStr.isEmpty()) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                    record.setCaptureTime(sdf.parse(timeStr));
                } catch (Exception e) {
                    log.warn("解析时间格式失败: {}", timeStr, e);
                    record.setCaptureTime(new java.util.Date());
                }
            } else {
                record.setCaptureTime(new java.util.Date());
            }
            
            record.setMatchStatus(1); // 匹配成功
            record.setDriverId(user.getId());
            // 相似度得分可以从人脸识别结果中获取，这里暂时设置为默认值
            record.setSimilarityScore(95.0);
            
            faceComparisonRecordService.saveRecord(record);
            log.info("保存抓拍摄像结果成功，车牌号: {}, 用户ID: {}", vid, user.getId());
            
            // 处理driver_vehicle_order订单
            handleDriverVehicleOrder(vid, user, response);
        } catch (Exception e) {
            log.error("保存抓拍摄像结果失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 处理司机车辆订单
     * @param licensePlate 车牌号
     * @param user 匹配到的司机用户
     */
    private void handleDriverVehicleOrder(String licensePlate, DriverUser user,AppRwaCaptureFaceResponse response) {
        try {
            // 1. 根据车牌号查询车辆信息
            VehicleHonqi vehicle = getVehicleByLicensePlate(licensePlate);
            if (vehicle == null) {
                log.warn("未找到车牌号对应的车辆: {}", licensePlate);
                return;
            }
            
            // 2. 查询当前车牌号的运行中订单
            DriverVehicleOrder runningOrder = getRunningOrderByVehicleId(vehicle.getId());
            
            if (runningOrder != null) {
                // 3. 检查订单是否属于当前用户
                if (runningOrder.getDriverId().equals(user.getId())) {
                    // 3.1 同一用户，不做操作
                    log.info("车牌号 {} 已有运行中订单，且属于同一用户 {}，不做操作", 
                            licensePlate, user.getId());
                    return;
                } else {
                    // 3.2 不同用户，结束之前的订单，创建新订单
                    log.info("车牌号 {} 已有运行中订单，但属于不同用户，结束之前订单并创建新订单", licensePlate);
                    // 结束之前的订单
                    stopOrder(runningOrder);
                    // 创建新订单
                    createNewOrder(vehicle, user, response);
                }
            } else {
                // 4. 没有运行中订单，创建新订单
                log.info("车牌号 {} 没有运行中订单，创建新订单", licensePlate);
                createNewOrder(vehicle, user,response);
            }
        } catch (Exception e) {
            log.error("处理司机车辆订单失败，车牌号: {}, 司机ID: {}, 错误: {}", 
                    licensePlate, user.getId(), e.getMessage(), e);
        }
    }

    /**
     * 处理未匹配的车辆订单（暂停运行中的订单）
     * @param licensePlate 车牌号
     */
    private void handleUnmatchedVehicleOrder(String licensePlate) {
        try {
            // 1. 根据车牌号查询车辆信息
            VehicleHonqi vehicle = getVehicleByLicensePlate(licensePlate);
            if (vehicle == null) {
                log.warn("未找到车牌号对应的车辆: {}", licensePlate);
                return;
            }
            
            // 2. 查询当前车牌号的运行中订单
            DriverVehicleOrder runningOrder = getRunningOrderByVehicleId(vehicle.getId());
            
            if (runningOrder != null) {
                // 3. 暂停订单
                pauseOrder(runningOrder);
                log.info("车牌号 {} 人脸无法识别，暂停运行中的订单", licensePlate);
            }
        } catch (Exception e) {
            log.error("处理未匹配车辆订单失败，车牌号: {}, 错误: {}", 
                    licensePlate, e.getMessage(), e);
        }
    }

    /**
     * 获取车辆的运行中订单
     */
    private DriverVehicleOrder getRunningOrderByVehicleId(Long vehicleId) {
        try {
            // 查询该车辆的运行中订单（状态为4）
            List<DriverVehicleOrder> orders = driverVehicleOrderService.lambdaQuery()
                    .eq(DriverVehicleOrder::getVehicleId, vehicleId)
                    .eq(DriverVehicleOrder::getOrderStatus, 4) // 4=运行中
                    .list();
            return orders != null && !orders.isEmpty() ? orders.get(0) : null;
        } catch (Exception e) {
            log.error("查询运行中订单失败: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 结束订单
     */
    private void stopOrder(DriverVehicleOrder order) {
        try {
            order.setOrderStatus(1); // 已结单
            order.setActualReturnTime(LocalDateTime.now());
            order.setUpdateTime(LocalDateTime.now());
            driverVehicleOrderService.updateById(order);
            log.info("结束订单成功，订单号: {}", order.getOrderNo());
        } catch (Exception e) {
            log.error("结束订单失败，订单号: {}, 错误: {}", 
                    order.getOrderNo(), e.getMessage(), e);
        }
    }

    /**
     * 暂停订单
     */
    private void pauseOrder(DriverVehicleOrder order) {
        try {
            order.setOrderStatus(1); // 已结单
            order.setUpdateTime(LocalDateTime.now());
            driverVehicleOrderService.updateById(order);
            log.info("暂停订单成功，订单号: {}", order.getOrderNo());
        } catch (Exception e) {
            log.error("暂停订单失败，订单号: {}, 错误: {}", 
                    order.getOrderNo(), e.getMessage(), e);
        }
    }

    /**
     * 创建新订单
     */
    private void createNewOrder(VehicleHonqi vehicle, DriverUser user,AppRwaCaptureFaceResponse response) {
        try {
            // 创建订单
            DriverVehicleOrder order = new DriverVehicleOrder();
            order.setDriverId(user.getId());
            order.setVehicleId(vehicle.getId());
            order.setOrderNo(generateOrderNo());
            order.setOrderStatus(0); // 运行中
            order.setPaymentStatus(1); // 已支付
            order.setActualPickupTime(LocalDateTimeUtils.parse(response.getResultMessage().getTime_s()));
            order.setTotalRent(BigDecimal.ZERO);
            order.setCreateTime(LocalDateTime.now());
            order.setUpdateTime(LocalDateTime.now());
            
            driverVehicleOrderService.save(order);
            log.info("创建司机车辆订单成功，订单号: {}, 司机ID: {}, 车辆ID: {}", 
                    order.getOrderNo(), user.getId(), vehicle.getId());
        } catch (Exception e) {
            log.error("创建司机车辆订单失败，车辆ID: {}, 司机ID: {}, 错误: {}", 
                    vehicle.getId(), user.getId(), e.getMessage(), e);
        }
    }

    /**
     * 根据车牌号查询车辆
     */
    private VehicleHonqi getVehicleByLicensePlate(String licensePlate) {
        try {
            List<VehicleHonqi> vehicleList = vehicleService.list();
            if (vehicleList != null) {
                for (VehicleHonqi vehicle : vehicleList) {
                    if (licensePlate.equals(vehicle.getLicensePlate())) {
                        return vehicle;
                    }
                }
            }
            return null;
        } catch (Exception e) {
            log.error("根据车牌号查询车辆失败: {}", licensePlate, e);
            return null;
        }
    }

    /**
     * 检查是否存在未完成的订单
     */
    private boolean hasUnfinishedOrder(Long driverId, Long vehicleId) {
        try {
            // 查询该司机该车辆的未完成订单（状态不是3-已结单）
            List<DriverVehicleOrder> orders = driverVehicleOrderService.lambdaQuery()
                    .eq(DriverVehicleOrder::getDriverId, driverId)
                    .eq(DriverVehicleOrder::getVehicleId, vehicleId)
                    .ne(DriverVehicleOrder::getOrderStatus, 3)
                    .list();
            return orders != null && !orders.isEmpty();
        } catch (Exception e) {
            log.error("检查未完成订单失败: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * 生成订单号
     */
    private String generateOrderNo() {
        return "RWA" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    /**
     * 处理停止运行的车辆订单（停止运行中的订单）
     * @param licensePlate 车牌号
     */
    private void handleStoppedVehicleOrder(String licensePlate) {
        try {
            // 1. 根据车牌号查询车辆信息
            VehicleHonqi vehicle = getVehicleByLicensePlate(licensePlate);
            if (vehicle == null) {
                log.warn("未找到车牌号对应的车辆: {}", licensePlate);
                return;
            }
            
            // 2. 查询当前车牌号的运行中订单
            DriverVehicleOrder runningOrder = getRunningOrderByVehicleId(vehicle.getId());
            
            if (runningOrder != null) {
                // 3. 停止订单
                stopOrder(runningOrder);
                log.info("车辆已停止运行，停止车牌号 {} 的运行中订单", licensePlate);
            }
        } catch (Exception e) {
            log.error("处理停止车辆订单失败，车牌号: {}, 错误: {}", 
                    licensePlate, e.getMessage(), e);
        }
    }

    /**
     * 保存车辆停止状态的记录
     */
    private void saveStoppedVehicleRecord(AppRwaCaptureFaceResponse response) {
        try {
            String vid = response.getResultMessage().getVid();
            DriverRwaFaceComparisonRecord record = new DriverRwaFaceComparisonRecord();
            record.setVid(vid);
            
            // 解析抓拍摄像时间
            String timeStr = response.getResultMessage().getTime_s();
            if (timeStr != null && !timeStr.isEmpty()) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                    record.setCaptureTime(sdf.parse(timeStr));
                } catch (Exception e) {
                    log.warn("解析时间格式失败: {}", timeStr, e);
                    record.setCaptureTime(new java.util.Date());
                }
            } else {
                record.setCaptureTime(new java.util.Date());
            }
            
            record.setMatchStatus(2); // 2-匹配失败（车辆已停止）
            record.setErrorMessage("车辆已停止运行");
            
            faceComparisonRecordService.saveRecord(record);
            log.info("保存车辆停止状态记录成功，车牌号: {}", vid);
        } catch (Exception e) {
            log.error("保存车辆停止状态记录失败: {}", e.getMessage(), e);
        }
    }

    @Override
    public String getTaskType() {
        return "RWA_CAPTURE_FACE";
    }
}
