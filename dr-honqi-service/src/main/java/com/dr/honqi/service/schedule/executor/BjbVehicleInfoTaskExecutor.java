package com.dr.honqi.service.schedule.executor;

import com.dr.honqi.common.clients.dragonrisehk.model.request.AppViewVehicleRequest;
import com.dr.honqi.common.clients.dragonrisehk.model.response.AppViewVehicleResponse;
import com.dr.honqi.common.clients.dragonrisehk.strategy.AppViewVehicleStrategy;
import com.dr.honqi.common.clients.CommonResponse;
import com.dr.honqi.service.entity.SysScheduleTask;
import com.dr.honqi.service.entity.VehicleHonqi;
import com.dr.honqi.service.schedule.TaskExecutor;
import com.dr.honqi.service.schedule.TaskResult;
import com.dr.honqi.service.service.VehicleHonqiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 车辆数据同步定时任务执行器
 * 用于调用viewdata/vehicle接口，同步车辆数据到本地vehicle表
 * 逻辑：
 * 1. 查询所有sync_status=0的车辆（从定时任务同步的车辆）
 * 2. 对每个车辆调用viewdata/vehicle接口获取详细信息
 * 3. 根据Vid匹配，更新本地车辆信息
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BjbVehicleInfoTaskExecutor implements TaskExecutor {

    private final VehicleHonqiService vehicleService;
    private final AppViewVehicleStrategy appViewVehicleStrategy;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        int successCount = 0;
        int failCount = 0;
        int updateCount = 0;
        int insertCount = 0;
        try {
            // 1. 调用viewdata/vehicle接口获取所有车辆数据
            // 注意：这里需要根据接口实际情况构建请求参数
            // 如果接口支持获取所有车辆，则不设置Vid参数
            AppViewVehicleRequest request = new AppViewVehicleRequest();
            // 暂时不设置Vid，尝试获取所有车辆
            // request.setPlate("");

            log.info("开始调用viewdata/vehicle接口获取车辆数据...");

            // 调用API
            CommonResponse<AppViewVehicleResponse> apiResp = appViewVehicleStrategy.invoke(request);

            AppViewVehicleResponse response = apiResp.getData();
            if (response == null || response.getResultData() == null) {
                log.warn("TridentAPI/realtime接口返回数据为空");
                return TaskResult.failure("接口返回数据为空", null, null, System.currentTimeMillis() - startTime, null);
            }

            AppViewVehicleResponse.ResultData[] vehicleList = response.getResultData();
            if (vehicleList == null || vehicleList.length == 0) {
                log.warn("TridentAPI/realtime接口返回车辆数据为空");
                return TaskResult.failure("接口返回车辆数据为空", null, null, System.currentTimeMillis() - startTime, null);
            }

            // 2. 处理返回的车辆数据列表
            for (AppViewVehicleResponse.ResultData data : vehicleList) {
                try {
                    String licensePlate = data.getVehNum(); // 使用VehNum作为车牌号
                    if (licensePlate == null || licensePlate.isEmpty()) {
                        log.warn("车辆车牌号为空，跳过");
                        failCount++;
                        continue;
                    }

                    // 3. 检查本地数据库中是否存在相同车牌号的车辆
                    VehicleHonqi existingVehicle = vehicleService.lambdaQuery()
                            .eq(VehicleHonqi::getLicensePlate, licensePlate)
                            .one();

                    if (existingVehicle != null) {
                        // 更新现有车辆
                        if (data.getDeviceId() != null) {
                            existingVehicle.setDeviceId(Long.parseLong(data.getDeviceId()));
                        }
                        existingVehicle.setComId(data.getCompanyId());
                        existingVehicle.setOwnerZhNm(data.getCompanyName());
                        existingVehicle.setUpdateTime(LocalDateTime.now());

                        vehicleService.updateById(existingVehicle);
                        updateCount++;
                        successCount++;
                    } else {
                        // 新增车辆
                        VehicleHonqi newVehicle = new VehicleHonqi();
                        newVehicle.setLicensePlate(licensePlate);
                        // 新的表结构没有 shopId 字段
                        if (data.getDeviceId() != null) {
                            newVehicle.setDeviceId(Long.parseLong(data.getDeviceId()));
                        }
                        newVehicle.setComId(data.getCompanyId());
                        newVehicle.setOwnerZhNm(data.getCompanyName());
                        newVehicle.setVehicleStatus(0); // 默认可租状态
                        newVehicle.setSyncStatus(0); // 定时任务同步
                        newVehicle.setCreateTime(LocalDateTime.now());
                        newVehicle.setUpdateTime(LocalDateTime.now());

                        vehicleService.save(newVehicle);
                        insertCount++;
                        successCount++;
                    }
                } catch (Exception e) {
                    failCount++;
                    log.error("处理车辆数据失败，错误: {}", e.getMessage(), e);
                }
            }

            String resultMsg = String.format("车辆同步完成，成功: %d, 失败: %d, 更新: %d, 新增: %d",
                    successCount, failCount, updateCount, insertCount);
            log.info(resultMsg);

            if (failCount > 0) {
                return TaskResult.failure(resultMsg, null, null, System.currentTimeMillis() - startTime, null);
            } else {
                return TaskResult.success(resultMsg, null, null, System.currentTimeMillis() - startTime);
            }
        } catch (Exception e) {
            log.error("执行车辆同步任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(),
                    null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    @Override
    public String getTaskType() {
        return "BJB_VEHICLE_INFO";
    }
}
