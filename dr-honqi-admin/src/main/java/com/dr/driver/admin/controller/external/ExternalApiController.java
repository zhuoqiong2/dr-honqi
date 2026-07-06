package com.dr.driver.admin.controller.external;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.config.AdminJwtConfig;
import com.dr.driver.common.common.dto.request.admin.AdminLoginRequest;
import com.dr.driver.common.common.dto.request.external.ExternalOrderRequest;
import com.dr.driver.common.common.util.PasswordEncoderUtil;
import com.dr.driver.service.entity.DriverVehicleOrderEventDetail;
import com.dr.driver.service.entity.Vehicle;
import com.dr.driver.service.entity.VehicleCharge;
import com.dr.driver.service.entity.admin.SysUser;
import com.dr.driver.service.mapper.DriverVehicleOrderEventDetailMapper;
import com.dr.driver.service.mapper.VehicleChargeMapper;
import com.dr.driver.service.mapper.VehicleMapper;
import com.dr.driver.service.service.SysUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 对外API接口（供第三方调用）
 */
@Slf4j
@RestController
@RequestMapping("/driver")
@Tag(name = "对外API接口")
@RequiredArgsConstructor
public class ExternalApiController {

    private final AdminJwtConfig adminJwtConfig;
    private final SysUserService sysUserService;
    private final DriverVehicleOrderEventDetailMapper driverVehicleOrderEventDetailMapper;
    private final VehicleMapper vehicleMapper;
    private final VehicleChargeMapper vehicleChargeMapper;
    @Qualifier("adminRedisTemplate")
    private final RedisTemplate<String, Object> redisTemplate;

    @PostMapping("/login")
    @Operation(summary = "外部登录接口")
    public ApiResult<Object> login(@Validated @RequestBody AdminLoginRequest request) {
        try {
            // 查询用户
            SysUser user = sysUserService.getByUsername(request.getUsername());
            if (user == null) {
                return ApiResult.fail(401, "用户名不存在");
            }

            // 检查账号状态
            if (user.getStatus() == 0) {
                return ApiResult.fail(401, "账号已被禁用");
            }

            // 验证密码
            if (!PasswordEncoderUtil.matches(request.getPassword(), user.getPassword())) {
                return ApiResult.fail(401, "密码错误");
            }

            // 生成token，根据用户类型设置标记
            long expireTime = 5 * 60 * 1000; // 5分钟
            Integer userType = user.getUserType() != null ? user.getUserType() : 1;
            String type = (userType == 2) ? "external" : "admin";
            String token = adminJwtConfig.createToken(user.getUserId(), user.getUsername(), type, expireTime);

            // 存储token到Redis，带用户类型标记
            String tokenKey = "admin:token:" + token;
            String userTypeStr = userType.toString();
            redisTemplate.opsForValue().set(tokenKey, userTypeStr, expireTime / 1000);

            Map<String, Object> resultMap = new HashMap<>();
            resultMap.put("token", token);
            return ApiResult.success(resultMap);
        } catch (Exception e) {
            log.error("外部登录失败: {}", e.getMessage());
            return ApiResult.fail(401, "登录失败：" + e.getMessage());
        }
    }

    @PostMapping("/orderList")
    @Operation(summary = "查询取车时间")
    public ApiResult<Object> queryOrdersByPickupTime(@Validated @RequestBody ExternalOrderRequest request) {
        try {
            LocalDate startDate = LocalDate.parse(request.getStartTime());
            LocalDate endDate = LocalDate.parse(request.getEndTime());

            LocalDateTime startDateTime = startDate.atStartOfDay();
            LocalDateTime endDateTime = endDate.atTime(LocalTime.MAX);

            // 查询车辆ID
            Vehicle vehicle = vehicleMapper.selectOne(
                    new QueryWrapper<Vehicle>().eq("license_plate", request.getVid()));
            if (vehicle == null) {
                return ApiResult.fail(400, "车牌号不存在");
            }
            Long vehicleId = vehicle.getId();

            log.info("查询条件: startTime={}, endDateTime={}, vehicleId={}", startDateTime, endDateTime, vehicleId);

            // 使用MyBatis连表查询
            List<DriverVehicleOrderEventDetail> orders = driverVehicleOrderEventDetailMapper.selectByTimeRange(
                    startDateTime, endDateTime, vehicleId);

            log.info("查询结果数量: {}", orders != null ? orders.size() : 0);

            // 转换结果格式
            List<Map<String, Object>> result = new ArrayList<>();
            for (DriverVehicleOrderEventDetail order : orders) {
                Map<String, Object> item = new HashMap<>();
                item.put("vnm", request.getVid());
                item.put("startTime", order.getStartTime());
                item.put("endTime", order.getEndTime());
                result.add(item);
            }

            return ApiResult.success(result);
        } catch (Exception e) {
            log.error("查询订单失败: {}", e.getMessage());
            return ApiResult.fail(500, "查询失败：" + e.getMessage());
        }
    }

    @PostMapping("/batterySwapList")
    @Operation(summary = "查询换电数据")
    public ApiResult<Object> queryBatterySwapList(@Validated @RequestBody ExternalOrderRequest request) {
        try {
            String startDate = request.getStartTime();
            String endDate = request.getEndTime();

            log.info("查询换电数据: startDate={}, endDate={}", startDate, endDate);

            // 查询charge_date在范围内的数据
            List<VehicleCharge> charges = vehicleChargeMapper.selectListByChargeDateRange(startDate, endDate);

            log.info("查询结果数量: {}", charges != null ? charges.size() : 0);

            // 转换结果格式
            List<Map<String, Object>> result = new ArrayList<>();
            assert charges != null;
            for (VehicleCharge charge : charges) {
                Map<String, Object> item = getStringObjectMap(charge);
                result.add(item);
            }

            return ApiResult.success(result);
        } catch (Exception e) {
            log.error("查询换电数据失败: {}", e.getMessage());
            return ApiResult.fail(500, "查询失败：" + e.getMessage());
        }
    }

    private Map<String, Object> getStringObjectMap(VehicleCharge charge) {
        Map<String, Object> item = new HashMap<>();
        item.put("orderId", charge.getOrderId());
        item.put("userId", charge.getUserId());
        item.put("chargeAmount", charge.getChargeAmount());
        item.put("plateNumber", charge.getPlateNumber());
        item.put("stationName", charge.getStationName());
        item.put("stationId", charge.getStationId());
        item.put("orderTime", charge.getOrderTime());
        item.put("opCompanyName", charge.getOpCompanyName());
        return item;
    }
}