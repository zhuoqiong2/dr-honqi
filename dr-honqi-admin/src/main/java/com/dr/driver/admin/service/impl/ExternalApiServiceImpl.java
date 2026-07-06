package com.dr.driver.admin.service.impl;

import cn.hutool.core.util.IdUtil;
import com.dr.driver.common.common.dto.request.admin.AddVehicleRequest;
import com.dr.driver.common.common.dto.response.admin.AddVehicleResponse;
import com.dr.driver.admin.service.ExternalApiService;
import com.dr.driver.service.entity.Vehicle;
import com.dr.driver.service.entity.VehicleOwner;
import com.dr.driver.service.service.VehicleService;
import com.dr.driver.service.service.VehicleOwnerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 外部API服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalApiServiceImpl implements ExternalApiService {

    private final VehicleService vehicleService;
    private final VehicleOwnerService vehicleOwnerService;

    /**
     * 添加车辆
     * @param request 添加车辆请求参数
     * @return 添加车辆响应参数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AddVehicleResponse addVehicle(AddVehicleRequest request) {
        AddVehicleResponse response = new AddVehicleResponse();

        try {
            // 1. 创建车主信息
            VehicleOwner vehicleOwner = new VehicleOwner();
            long ownerId = System.currentTimeMillis() % 1000000L; // 使用当前时间戳的后6位作为车主ID
            vehicleOwner.setOwnerId(ownerId);
            vehicleOwner.setVid(""); // 临时设置为空字符串，后续会更新为实际的车辆ID
            vehicleOwner.setZhName(request.getZhName() != null ? (request.getZhName().length() > 20 ? request.getZhName().substring(0, 20) : request.getZhName()) : "");
            vehicleOwner.setEngName(request.getEngName() != null ? (request.getEngName().length() > 20 ? request.getEngName().substring(0, 20) : request.getEngName()) : "");
            vehicleOwner.setWapp(request.getWapp() != null ? (request.getWapp().length() > 15 ? request.getWapp().substring(0, 15) : request.getWapp()) : "");
            vehicleOwner.setPhone(request.getPhone() != null ? (request.getPhone().length() > 15 ? request.getPhone().substring(0, 15) : request.getPhone()) : "");
            vehicleOwner.setCreateTime(LocalDateTime.now());
            vehicleOwner.setUpdateTime(LocalDateTime.now());

            boolean ownerSaved = vehicleOwnerService.save(vehicleOwner);
            if (!ownerSaved) {
                log.error("保存车主信息失败");
                response.setSuccess(false);
                response.setMessage("保存车主信息失败");
                return response;
            }

            // 2. 创建车辆信息
            Vehicle vehicle = new Vehicle();
            vehicle.setOwnerId(ownerId); // 使用之前生成的车主ID
            vehicle.setShopId(0L); // 临时设置为0，后续可以根据实际情况更新
            vehicle.setLicensePlate(request.getLicensePlate() != null ? (request.getLicensePlate().length() > 10 ? request.getLicensePlate().substring(0, 10) : request.getLicensePlate()) : "");
            vehicle.setVehicleStatus(0); // 初始状态：可租
            vehicle.setCreateTime(LocalDateTime.now());
            vehicle.setUpdateTime(LocalDateTime.now());
            

            boolean vehicleSaved = vehicleService.save(vehicle);
            if (!vehicleSaved) {
                log.error("保存车辆信息失败");
                response.setSuccess(false);
                response.setMessage("保存车辆信息失败");
                return response;
            }

            // 3. 更新车主信息中的车辆ID
            String vehicleIdStr = String.valueOf(vehicle.getId());
            vehicleOwner.setVid(vehicleIdStr != null ? (vehicleIdStr.length() > 10 ? vehicleIdStr.substring(0, 10) : vehicleIdStr) : "");
            vehicleOwnerService.updateById(vehicleOwner);

            // 4. 设置响应参数
            response.setVehicleId(vehicle.getId());
            response.setOwnerId(vehicleOwner.getOwnerId());
            response.setSuccess(true);
            response.setMessage("添加车辆成功");

            log.info("添加车辆成功，车辆ID: {}, 车主ID: {}", vehicle.getId(), vehicleOwner.getOwnerId());
        } catch (Exception e) {
            log.error("添加车辆失败: {}", e.getMessage(), e);
            response.setSuccess(false);
            response.setMessage("添加车辆失败: " + e.getMessage());
        }

        return response;
    }
}
