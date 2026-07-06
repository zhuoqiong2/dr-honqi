package com.dr.driver.service.service.impl;


import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.constant.RedissonDistributedConstant;
import com.dr.driver.common.common.dto.request.app.AppCarRentalPlaceOrderRequest;

import com.dr.driver.common.common.util.RedissonLuaDistributedLockUtil;
import java.util.concurrent.TimeUnit;
import com.dr.driver.service.dto.RentalPaymentRequestDTO;
import com.dr.driver.service.dto.RentalPaymentResponseDTO;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.entity.DriverVehicleOrder;

import com.dr.driver.service.entity.Vehicle;
import com.dr.driver.service.entity.VehicleShop;
import com.dr.driver.service.mapper.VehicleMapper;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.DriverVehicleOrderService;
import com.dr.driver.service.service.VehicleService;
import com.dr.driver.service.service.WalletService;


import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dr.driver.service.service.VehicleShopService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * <p>
 * 车辆信息表 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-14
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleServiceImpl extends ServiceImpl<VehicleMapper, Vehicle> implements VehicleService {


    private final DriverVehicleOrderService driverVehicleOrderService;

    private final VehicleMapper vehicleMapper;

    private final VehicleShopService vehicleShopService;

    private final RedissonLuaDistributedLockUtil redissonLockUtil;

    private final DriverUserService driverUserService;

    private final WalletService walletService;





    @Override
    public List<Vehicle> appVehicleList() {
        return lambdaQuery()
                .eq(Vehicle::getVehicleStatus, 0)
                .list();
    }

    @Override
    public List<Vehicle> getVehiclesByShopId(Long shopId) {
        return lambdaQuery()
                .eq(Vehicle::getShopId, shopId)
                .eq(Vehicle::getVehicleStatus, 0) // 只查询可租状态的车辆
                .list();
    }

    @Override
    public IPage<Vehicle> pageWithCondition(Page<Vehicle> page, Map<String, Object> params) {
        // 构建查询条件
        LambdaQueryWrapper<Vehicle> queryWrapper = new LambdaQueryWrapper<>();
        // 车牌号模糊查询
        if (params.containsKey("vehicleCode") && params.get("vehicleCode") != null && !params.get("vehicleCode").toString().isEmpty()) {
            queryWrapper.like(Vehicle::getLicensePlate, params.get("vehicleCode"));
        }
        // 车辆品牌模糊查询（暂时注释掉，因为vehicleBrand字段已移除）
        // if (params.containsKey("vehicleName") && params.get("vehicleName") != null && !params.get("vehicleName").toString().isEmpty()) {
        //     queryWrapper.like(Vehicle::getVehicleBrand, params.get("vehicleName"));
        // }
        // 车辆状态精确查询
        if (params.containsKey("vehicleStatus") && params.get("vehicleStatus") != null) {
            queryWrapper.eq(Vehicle::getVehicleStatus, params.get("vehicleStatus"));
        }
        // 车行ID精确查询
        if (params.containsKey("shopId") && params.get("shopId") != null) {
            queryWrapper.eq(Vehicle::getShopId, params.get("shopId"));
        }
        
        return this.page(page, queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> appCarRentalPlaceOrder(AppCarRentalPlaceOrderRequest request) {
        Map<String, Object> result = new HashMap<>();
        
        // 检查车行
        VehicleShop vehicleShopResult = vehicleShopService.getById(request.getShopId());
        if (ObjectUtil.isEmpty(vehicleShopResult)){
            log.error("未找到对应的车行，无法进行租车下单，车行id:{}",request.getShopId());
            result.put("success", false);
            result.put("message", "未找到对应的车行，无法进行租车下单");
            return result;
        }

        if (vehicleShopResult.getStatus() == 0){
            log.error("改车行已经停业，无法在该车行下单，车行id:{}", request.getShopId());
            result.put("success", false);
            result.put("message", "该车行已经停业，无法在该车行下单");
            return result;
        }

        // 检查车辆
        Vehicle vehicleResult = vehicleMapper.selectById(request.getVehicleId());
        if (ObjectUtil.isEmpty(vehicleResult)){
            log.error("该车辆不存在，无法租用,车辆id:{}", request.getVehicleId());
            result.put("success", false);
            result.put("message", "该车辆不存在，无法租用");
            return result;
        }

        if (vehicleResult.getVehicleStatus() != 0){
            log.error("该车辆当前状态无法出租，车辆id:{},车辆状态:{}", request.getVehicleId(),vehicleResult.getVehicleStatus());
            result.put("success", false);
            result.put("message", "该车辆当前状态无法出租");
            return result;
        }

        // 当前用户
        Long currentUserId = AppUserContext.getCurrentUserId();
        
        if (currentUserId == null) {
            log.error("未找到当前用户信息，无法下单 - AppUserContext.getCurrentUserId() 返回 null");
            log.error("ThreadLocal状态检查 - USER_ID_THREAD_LOCAL: {}", AppUserContext.getAllUserInfo());
            result.put("success", false);
            result.put("message", "未找到当前用户信息，无法下单");
            return result;
        }

        DriverUser driverUserResult = driverUserService.getById(currentUserId);
        if (ObjectUtil.isEmpty(driverUserResult)) {
            log.error("未找到当前用户信息，无法下单 - AppUserContext.getCurrentUserId() 返回 null");
            log.error("ThreadLocal状态检查 - USER_ID_THREAD_LOCAL: {}", AppUserContext.getAllUserInfo());
            result.put("success", false);
            result.put("message", "未找到当前用户信息，无法下单");
            return result;
        }

        if (driverUserResult.getCarStatus() != 0){
            log.error("当前司机状态已经在租车中，无法继续租车 - 司机租车状态:{}", driverUserResult.getCarStatus());
            result.put("success", false);
            result.put("message", "当前司机状态已经在租车中，无法继续租车");
            return result;
        }

        try {
            // 使用分布式锁保护车辆状态更新
            String lockKey = String.format(RedissonDistributedConstant.VEHICLE_STATUS_LOCK_KEY, request.getVehicleId());
            RLock lock = redissonLockUtil.tryLock(lockKey, 5, 30, TimeUnit.SECONDS);
            
            if (lock == null) {
                log.error("获取车辆状态锁失败，无法下单，车辆id:{}", request.getVehicleId());
                result.put("success", false);
                result.put("message", "车辆正在处理中，请稍后再试");
                return result;
            }
            
            try {
                // 再次检查车辆状态（防止获取锁期间状态发生变化）
                Vehicle latestVehicle = vehicleMapper.selectById(request.getVehicleId());
                if (latestVehicle == null) {
                    log.error("该车辆不存在，无法租用,车辆id:{}", request.getVehicleId());
                    result.put("success", false);
                    result.put("message", "该车辆不存在，无法租用");
                    return result;
                }
                
                if (latestVehicle.getVehicleStatus() != 0) {
                    log.error("该车辆当前状态无法出租，车辆id:{},车辆状态:{}", request.getVehicleId(), latestVehicle.getVehicleStatus());
                    result.put("success", false);
                    result.put("message", "该车辆当前状态无法出租");
                    return result;
                }
                
                // 创建订单
                DriverVehicleOrder newDriverVehicleOrder = new DriverVehicleOrder();
                newDriverVehicleOrder.setId(IdUtil.getSnowflakeNextId());
                
                // 复制基本属性
                newDriverVehicleOrder.setVehicleId(request.getVehicleId());
                newDriverVehicleOrder.setTotalRent(request.getTotalRent());
                newDriverVehicleOrder.setRentalDuration(request.getRentalDuration());
                //newDriverVehicleOrder.setDrivingMileage(request.getDrivingMileage());
                
                // 设置时间字段（需要转换）
                if (request.getExpectPickupTime() != null && !request.getExpectPickupTime().isEmpty()) {
                    newDriverVehicleOrder.setExpectPickupTime(LocalDateTime.parse(request.getExpectPickupTime(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                }

                if (request.getExpectReturnTime() != null && !request.getExpectReturnTime().isEmpty()) {
                    newDriverVehicleOrder.setExpectReturnTime(LocalDateTime.parse(request.getExpectReturnTime(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                }

                // 设置订单信息
                newDriverVehicleOrder.setDriverId(currentUserId);
                newDriverVehicleOrder.setOrderNo("ORD" + newDriverVehicleOrder.getId());
                newDriverVehicleOrder.setOrderStatus(0); // 运行中
                newDriverVehicleOrder.setPaymentStatus(0); // 未支付
                newDriverVehicleOrder.setCreateTime(LocalDateTime.now());
                newDriverVehicleOrder.setUpdateTime(LocalDateTime.now());


                DriverUser newDriverUser = new DriverUser();
                newDriverUser.setId(driverUserResult.getId());
                newDriverUser.setCarStatus(1);
                driverUserService.updateById(newDriverUser);

                // 保存订单
                driverVehicleOrderService.save(newDriverVehicleOrder);
                
                // 更新车辆状态
                Vehicle newVehicle = new Vehicle();
                newVehicle.setId(latestVehicle.getId());
                newVehicle.setVehicleStatus(1); // 待审核
                vehicleMapper.updateById(newVehicle);
                
                // 返回成功结果
                result.put("success", true);
                result.put("message", "租车下单成功");
                result.put("orderId", newDriverVehicleOrder.getId());
                result.put("orderNo", newDriverVehicleOrder.getOrderNo());
                result.put("carStatus", newDriverUser.getCarStatus());

            } finally {
                // 释放锁
                redissonLockUtil.unlock(lock);
            }
            
        } catch (Exception e) {
            log.error("租车下单失败: {}", e.getMessage(), e);
            result.put("success", false);
            result.put("message", "租车下单失败: " + e.getMessage());
        }
        
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RentalPaymentResponseDTO rentalPay(RentalPaymentRequestDTO requestDTO) {
        log.info("租车付款请求: {}", requestDTO);

        String orderNo = requestDTO.getOrderNo();
        Long driverId = AppUserContext.getCurrentUserId();

        // 验证订单存在且状态正确
        DriverVehicleOrder order = driverVehicleOrderService.lambdaQuery()
                .eq(DriverVehicleOrder::getOrderNo, orderNo)
                .eq(DriverVehicleOrder::getDriverId, driverId)
                .one();

        if (order == null) {
            throw new RuntimeException("订单不存在");
        }

        if (order.getPaymentStatus() != 0) {
            throw new RuntimeException("订单已支付");
        }

        BigDecimal amount = order.getTotalRent();

        // 扣减钱包余额
        // 生成唯一操作标识
        String operationId = UUID.randomUUID().toString();
        boolean deducted = walletService.subtractWalletAmountTotalBalance(driverId, amount, "租车付款", 2, operationId);
        if (!deducted) {
            throw new RuntimeException("余额不足");
        }

        // 更新订单支付状态
        order.setPaymentStatus(1); // 已支付
        order.setUpdateTime(LocalDateTime.now());
        driverVehicleOrderService.updateById(order);

        RentalPaymentResponseDTO response = new RentalPaymentResponseDTO();
        response.setMessage("付款成功");
        return response;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean rentalRefund(String orderNo, Long driverId, BigDecimal amount) {
        log.info("租车退款请求: orderNo={}, driverId={}, amount={}", orderNo, driverId, amount);

        // 退还钱包余额
        // 生成唯一操作标识
        String operationId = UUID.randomUUID().toString();
        boolean refunded = walletService.addWalletAmountTotalBalance(driverId, amount, "租车退款", 2, operationId);
        if (!refunded) {
            throw new RuntimeException("退款失败");
        }

        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean returnVehicle(String orderNo, Long driverId, Long vehicleId, Long returnShopId) {
        log.info("还车请求: orderNo={}, driverId={}, vehicleId={}, returnShopId={}", orderNo, driverId, vehicleId, returnShopId);

        try {
            // 使用分布式锁保护车辆状态更新
            String lockKey = String.format(RedissonDistributedConstant.VEHICLE_STATUS_LOCK_KEY, vehicleId);
            RLock lock = redissonLockUtil.tryLock(lockKey, 5, 30, TimeUnit.SECONDS);
            
            if (lock == null) {
                log.error("获取车辆状态锁失败，无法还车，车辆id:{}", vehicleId);
                throw new RuntimeException("车辆正在处理中，请稍后再试");
            }
            
            try {
                // 验证订单存在且状态正确
                DriverVehicleOrder order = driverVehicleOrderService.lambdaQuery()
                        .eq(DriverVehicleOrder::getOrderNo, orderNo)
                        .eq(DriverVehicleOrder::getDriverId, driverId)
                        .eq(DriverVehicleOrder::getVehicleId, vehicleId)
                        .one();

                if (order == null) {
                    log.error("订单不存在或与车辆不匹配: orderNo={}, driverId={}, vehicleId={}", orderNo, driverId, vehicleId);
                    throw new RuntimeException("订单不存在或与车辆不匹配");
                }

                if (order.getOrderStatus() != 1) {
                    log.error("订单状态不正确，无法还车: orderNo={}, status={}", orderNo, order.getOrderStatus());
                    throw new RuntimeException("订单状态不正确，无法还车");
                }

                // 验证车辆存在且状态正确
                Vehicle vehicle = this.getById(vehicleId);
                if (vehicle == null) {
                    log.error("车辆不存在: vehicleId={}", vehicleId);
                    throw new RuntimeException("车辆不存在");
                }

                if (vehicle.getVehicleStatus() != 1) {
                    log.error("车辆状态不正确，无法还车: vehicleId={}, status={}", vehicleId, vehicle.getVehicleStatus());
                    throw new RuntimeException("车辆状态不正确，无法还车");
                }

                // 验证司机存在且状态正确
                DriverUser driverUser = driverUserService.getById(driverId);
                if (driverUser == null) {
                    log.error("司机不存在: driverId={}", driverId);
                    throw new RuntimeException("司机不存在");
                }

                if (driverUser.getCarStatus() != 1) {
                    log.error("司机状态不正确，无法还车: driverId={}, status={}", driverId, driverUser.getCarStatus());
                    throw new RuntimeException("司机状态不正确，无法还车");
                }

                // 验证还车车行存在
                VehicleShop returnShop = vehicleShopService.getById(returnShopId);
                if (returnShop == null) {
                    log.error("还车车行不存在: returnShopId={}", returnShopId);
                    throw new RuntimeException("还车车行不存在");
                }

                if (returnShop.getStatus() == 0) {
                    log.error("还车车行已停业: returnShopId={}", returnShopId);
                    throw new RuntimeException("还车车行已停业");
                }

                // 更新车辆状态为可租
                vehicle.setVehicleStatus(0);
                vehicle.setShopId(returnShopId); // 更新车辆所属车行
                vehicle.setUpdateTime(LocalDateTime.now());
                this.updateById(vehicle);

                // 更新订单状态为已完成
                order.setOrderStatus(1); // 已结单
                order.setActualReturnTime(LocalDateTime.now());
                order.setUpdateTime(LocalDateTime.now());
                driverVehicleOrderService.updateById(order);

                // 更新司机状态为无车
                driverUser.setCarStatus(0);
                driverUser.setUpdateTime(LocalDateTime.now());
                driverUserService.updateById(driverUser);

                log.info("还车成功: orderNo={}, driverId={}, vehicleId={}, returnShopId={}", orderNo, driverId, vehicleId, returnShopId);
                return true;
            } finally {
                // 释放锁
                redissonLockUtil.unlock(lock);
            }
        } catch (RuntimeException e) {
            log.error("还车失败: {}", e.getMessage(), e);
            throw e;
        } catch (Exception e) {
            log.error("还车异常: {}", e.getMessage(), e);
            throw new RuntimeException("还车失败: " + e.getMessage());
        }
    }

}
