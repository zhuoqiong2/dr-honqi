package com.dr.honqi.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.honqi.common.common.constant.RedissonDistributedConstant;
import com.dr.honqi.common.common.context.AppUserContext;
import com.dr.honqi.common.common.dto.PageDTO;
import com.dr.honqi.common.common.dto.request.app.AppOrderListRequest;
import com.dr.honqi.common.common.dto.OrderPageParamDTO;
import com.dr.honqi.common.common.dto.response.AdminOrderResponse;
import com.dr.honqi.common.common.dto.response.app.DriverLatestOrderResponse;
import com.dr.honqi.common.common.dto.response.app.DriverOrderListResponse;
import com.dr.honqi.common.common.enums.ResultCodeEnum;
import com.dr.honqi.common.common.exception.BusinessException;
import com.dr.honqi.common.common.util.PageUtil;
import com.dr.honqi.common.common.util.RedissonLuaDistributedLockUtil;
import com.dr.honqi.service.entity.*;
import com.dr.honqi.service.mapper.DriverVehicleOrderDetailMapper;
import com.dr.honqi.service.mapper.DriverVehicleOrderMapper;
import com.dr.honqi.service.mapper.RentalOrderMapper;
import com.dr.honqi.service.mapper.VehicleChargeMapper;
import com.dr.honqi.service.mapper.VehicleHonqiMapper;
import com.dr.honqi.service.service.DriverUserService;
import com.dr.honqi.service.service.VehicleHonqiService;
import com.dr.honqi.service.entity.VehicleHonqi;
import com.dr.honqi.service.service.OrderService;
import com.dr.honqi.service.service.WalletService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * <p>
 * 租车订单表 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl extends ServiceImpl<RentalOrderMapper, DriverVehicleOrder> implements OrderService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final RedissonLuaDistributedLockUtil redissonLockUtil;
    private final VehicleHonqiMapper vehicleMapper;
    private final DriverVehicleOrderMapper driverVehicleOrderMapper;
    private final DriverUserService driverUserService;
    private final VehicleHonqiService vehicleService;
    private final WalletService walletService;
    private final DriverVehicleOrderDetailMapper driverVehicleOrderDetailMapper;
    private final VehicleChargeMapper vehicleChargeMapper;

    /**
     * 验证审批状态
     *
     * @param orderStatus 审批状态
     * @param result      结果映射
     */
    private void validateReviewStatus(Integer orderStatus, Map<String, Object> result) {
        if (orderStatus != 1 && orderStatus != 2) {
            log.error("审批状态不正确，无法审批，审批状态为:{}", orderStatus);
            result.put("success", false);
            result.put("message", "审批状态不正确");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> reviewOrder(Long orderId, Integer orderStatus, String remarks) {
        Map<String, Object> result = new HashMap<>();

        try {

            // 验证审批状态
            validateReviewStatus(orderStatus, result);
            if (!result.getOrDefault("success", true).equals(true)) {
                return result;
            }

            // 查找订单
            DriverVehicleOrder order = this.getById(orderId);
            if (order == null) {
                log.error("订单不存在，无法审批，订单id:{}", orderId);
                result.put("success", false);
                result.put("message", "订单不存在");
                return result;
            }

            // 检查订单状态
            if (order.getOrderStatus() != 0) {
                log.error("订单状态不是待审批，无法审批，订单id:{},当前状态:{}", orderId, order.getOrderStatus());
                result.put("success", false);
                result.put("message", "订单状态不是待审批");
                return result;
            }

            // 使用分布式锁保护订单状态更新
            String lockKey = String.format(RedissonDistributedConstant.VEHICLE_STATUS_LOCK_KEY, order.getVehicleId());
            RLock lock = null;
            int retryCount = 3;
            int currentRetry = 0;

            while (lock == null && currentRetry < retryCount) {
                currentRetry++;
                log.debug("尝试获取车辆状态锁，第{}次尝试，lockKey={}, orderId={}", currentRetry, lockKey, orderId);
                lock = redissonLockUtil.tryLock(lockKey, 5, 30, TimeUnit.SECONDS);

                if (lock == null && currentRetry < retryCount) {
                    // 重试间隔，避免立即重试导致的锁竞争
                    try {
                        Thread.sleep(100L * currentRetry);
                    } catch (InterruptedException e) {
                        log.error("获取锁重试等待被中断", e);
                        Thread.currentThread().interrupt();
                    }
                }
            }

            if (lock == null) {
                log.error("获取车辆状态锁失败，无法审批订单，订单id:{}, 已尝试{}次", orderId, retryCount);
                result.put("success", false);
                result.put("message", "车辆正在处理中，请稍后再试");
                return result;
            }

            try {
                // 再次检查订单状态（防止获取锁期间状态发生变化）
                DriverVehicleOrder driverVehicleOrderResult = this.getById(orderId);
                if (driverVehicleOrderResult == null) {
                    log.error("订单不存在，无法审批，订单id:{}", orderId);
                    result.put("success", false);
                    result.put("message", "订单不存在");
                    return result;
                }

                if (driverVehicleOrderResult.getOrderStatus() != 0) {
                    log.error("订单状态不是待审批，无法审批，订单id:{},当前状态:{}", orderId, driverVehicleOrderResult.getOrderStatus());
                    result.put("success", false);
                    result.put("message", "订单状态不是待审批");
                    return result;
                }

                // 检查车辆状态
                VehicleHonqi vehicle = vehicleMapper.selectById(order.getVehicleId());
                if (vehicle == null) {
                    log.error("车辆不存在，无法审批订单，订单id:{},车辆id:{}", orderId, order.getVehicleId());
                    result.put("success", false);
                    result.put("message", "车辆不存在");
                    return result;
                }

                if (vehicle.getVehicleStatus() != 1) {
                    log.error("车辆当前状态无法租用，无法审批订单，订单id:{},车辆id:{},车辆状态:{}", orderId, order.getVehicleId(), vehicle.getVehicleStatus());
                    result.put("success", false);
                    result.put("message", "车辆当前状态无法租用");
                    return result;
                }

                DriverVehicleOrder newDriverVehicleOrder = new DriverVehicleOrder();
                newDriverVehicleOrder.setId(driverVehicleOrderResult.getId());
                // 更新订单状态为待取车
                newDriverVehicleOrder.setOrderStatus(orderStatus);
                newDriverVehicleOrder.setRemarks(remarks);
                newDriverVehicleOrder.setUpdateTime(LocalDateTime.now());
                driverVehicleOrderMapper.updateById(newDriverVehicleOrder);
                // 更新车辆状态为已租用
                VehicleHonqi newVehicle = new VehicleHonqi();
                newVehicle.setId(vehicle.getId());
                //如果审批拒绝司机状态改为可租用
                if (orderStatus == 2) {
                    // 检查订单是否已支付，如果已支付则退还金额
                    if (driverVehicleOrderResult.getPaymentStatus() == 1) {
                        // 生成操作唯一标识，确保幂等性
                        String operationId = String.format("refund:order:%s:%s", orderId, System.currentTimeMillis());

                        // 退还用户支付的金额
                        boolean refunded = walletService.addWalletAmountTotalBalance(
                                driverVehicleOrderResult.getDriverId(),
                                driverVehicleOrderResult.getTotalRent(),
                                "订单审批拒绝退款",
                                2, // 租车类型
                                operationId
                        );
                        if (!refunded) {
                            log.error("订单审批拒绝退款失败，订单id:{}，司机id:{}，金额:{}，operationId:{}",
                                    orderId, driverVehicleOrderResult.getDriverId(), driverVehicleOrderResult.getTotalRent(), operationId);
                            throw new RuntimeException("订单审批拒绝退款失败");
                        } else {
                            log.info("订单审批拒绝退款成功，订单id:{}，司机id:{}，金额:{}，operationId:{}",
                                    orderId, driverVehicleOrderResult.getDriverId(), driverVehicleOrderResult.getTotalRent(), operationId);
                        }
                    }

                    DriverUser driverUserResult = driverUserService.getById(order.getDriverId());
                    driverUserResult.setCarStatus(0);
                    driverUserService.updateById(driverUserResult);
                    newVehicle.setVehicleStatus(0);
                } else {
                    newVehicle.setVehicleStatus(2);
                }
                vehicleMapper.updateById(newVehicle);

                // 返回成功结果
                result.put("success", true);
                result.put("message", "订单审批成功");
                result.put("orderId", orderId);
                result.put("orderStatus", newDriverVehicleOrder.getOrderStatus());

            } finally {
                // 释放锁
                redissonLockUtil.unlock(lock);
            }
        } catch (Exception e) {
            log.error("审批订单失败: {}", e.getMessage(), e);
            result.put("success", false);
            result.put("message", "审批订单失败: " + e.getMessage());
        }
        return result;
    }

    @Override
    public List<DriverVehicleOrder> getRentingOrdersByDriverId(Long driverId) {
        return this.lambdaQuery()
                .eq(DriverVehicleOrder::getDriverId, driverId)
                .eq(DriverVehicleOrder::getOrderStatus, 1) // 1-用车中
                .list();
    }

    @Override
    public List<Map<String, Object>> getRentingOrdersWithVehicleInfoByDriverId(Long driverId) {
        // 使用连表查询获取租用中的订单及其车辆信息
        return driverVehicleOrderMapper.selectRentingOrdersWithVehicleInfoByDriverId(driverId);
    }

    @Override
    public List<DriverVehicleOrder> getAllOrdersByDriverId(Long driverId) {
        return this.lambdaQuery()
                .eq(DriverVehicleOrder::getDriverId, driverId)
                .orderByDesc(DriverVehicleOrder::getCreateTime) // 按创建时间倒序排列
                .list();
    }

    @Override
    public PageDTO<DriverOrderListResponse> getOrderPageList(AppOrderListRequest request) {
        Long driverId = AppUserContext.getCurrentUserId();
        if (driverId == null) {
            throw new BusinessException(ResultCodeEnum.TOKEN_INVALID);
        }

        // 使用PageUtil创建分页对象
        Page<Map<String, Object>> page = PageUtil.createPage(request.getPage(), request.getPageSize());

        // 分页查询
        IPage<Map<String, Object>> orderPage = driverVehicleOrderMapper.selectOrderPageList(page, driverId,
                request.getOrderStatus(),
                request.getSettleStatus(),
                request.getLicensePlate(),
                request.getStartPickupTime(),
                request.getEndPickupTime(),
                request.getStartReturnTime(),
                request.getEndReturnTime());

        // 转换为PageDTO响应
        PageDTO<DriverOrderListResponse> result = new PageDTO<>();
        result.setPage((int) page.getCurrent());
        result.setPageSize((int) page.getSize());
        result.setTotal((int) orderPage.getTotal());
        result.setRecords(orderPage.getRecords().stream().map(this::convertMapToOrderResponse).collect(java.util.stream.Collectors.toList()));
        return result;
    }

    /**
     * 将Map转换为订单响应对象
     */
    private DriverOrderListResponse convertMapToOrderResponse(Map<String, Object> order) {
        DriverOrderListResponse response = new DriverOrderListResponse();
        response.setOrderId(getLong(order, "order_id"));
        response.setDriverId(getLong(order, "driver_id"));
        response.setVehicleId(getLong(order, "vehicle_id"));
        response.setOrderNo(getString(order, "order_no"));
        response.setActualPickupTime(getLocalDateTime(order, "actual_pickup_time"));
        response.setActualReturnTime(getLocalDateTime(order, "actual_return_time"));
        response.setRentalDuration(getBigDecimal(order, "rental_duration"));
        response.setDrivingMileage(getBigDecimal(order, "driving_mileage"));
        response.setOrderStatus(getInteger(order, "order_status"));
        response.setTotalRent(getBigDecimal(order, "total_rent"));
        response.setPaymentStatus(getInteger(order, "payment_status"));
        response.setCreateTime(getLocalDateTime(order, "create_time"));
        response.setUpdateTime(getLocalDateTime(order, "update_time"));
        response.setRemarks(getString(order, "remarks"));
        response.setPosMoneyTotal(getBigDecimal(order, "pos_money_total"));
        response.setPosCount(getInteger(order, "pos_count"));
        response.setPosCashAmount(getBigDecimal(order, "pos_cash_amount"));
        response.setPosCashCount(getInteger(order, "pos_cash_count"));
        response.setHasViolation(getInteger(order, "has_violation"));
        response.setViolationCount(getInteger(order, "violation_count"));
        response.setPosSettleStatus(getInteger(order, "pos_settle_status"));
        response.setDailySettleStatus(getInteger(order, "daily_settle_status"));
        response.setLicensePlate(getString(order, "license_plate"));
        return response;
    }

    /**
     * 获取Long值
     */
    private Long getLong(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        return Long.parseLong(value.toString());
    }

    /**
     * 获取BigDecimal值
     */
    private BigDecimal getBigDecimal(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        return new BigDecimal(value.toString());
    }

    /**
     * 获取Integer值
     */
    private Integer getInteger(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value instanceof Boolean) {
            return (Boolean) value ? 1 : 0;
        }
        return Integer.parseInt(value.toString());
    }

    /**
     * 获取String值
     */
    private String getString(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value != null ? value.toString() : null;
    }

    /**
     * 获取LocalDateTime值
     */
    private LocalDateTime getLocalDateTime(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDateTime) {
            return (LocalDateTime) value;
        }
        return LocalDateTime.parse(value.toString());
    }

    @Override
    public List<OrderWithVehicleInfo> getAllRentingOrdersWithVehicleInfo() {
        // 使用连表查询获取所有order_status为1的订单及其车辆信息
        return driverVehicleOrderMapper.selectAllOrdersWithVehicleInfoByOrderStatus();
    }

    @Override
    public List<OrderWithVehicleInfo> getUnsettledOrdersWithVehicleInfo() {
        // 查询已结单但未结算的订单
        return driverVehicleOrderMapper.selectUnsettledOrdersWithVehicleInfo();
    }

    @Override
    public List<OrderWithVehicleInfo> getOrdersByConditions(List<Long> driverIds, List<Long> vids, String startTime, String endTime) {
        return driverVehicleOrderMapper.selectOrdersByConditions(driverIds, vids, startTime, endTime);
    }

    @Override
    public List<DriverVehicleOrderDetail> appByOrderNoFindOrderDetailList(String orderNo) {
        return driverVehicleOrderDetailMapper.appGetByOrderNoOrderDetailList(orderNo);
    }

    @Override
    public boolean updateMileMeterTotal(Long orderId, BigDecimal additionalMileage) {
        try {
            // 查询订单
            DriverVehicleOrder order = this.getById(orderId);
            if (order == null) {
                log.error("订单不存在，无法更新里程数，订单ID: {}", orderId);
                return false;
            }

            // 计算新的里程数
            BigDecimal currentMileage = order.getMileMeterTotal() != null ? order.getMileMeterTotal() : BigDecimal.ZERO;
            BigDecimal newMileage = currentMileage.add(additionalMileage);

            // 更新订单
            DriverVehicleOrder updateOrder = new DriverVehicleOrder();
            updateOrder.setId(orderId);
            updateOrder.setMileMeterTotal(newMileage);
            updateOrder.setUpdateTime(LocalDateTime.now());

            boolean result = this.updateById(updateOrder);
            if (result) {
                log.debug("更新订单里程数成功，订单ID: {}, 新增里程: {}, 总里程: {}", orderId, additionalMileage, newMileage);
            } else {
                log.error("更新订单里程数失败，订单ID: {}", orderId);
            }
            return result;
        } catch (Exception e) {
            log.error("更新订单里程数异常，订单ID: {}, 错误: {}", orderId, e.getMessage(), e);
            return false;
        }
    }

    @Override
    public boolean updateDrivingMileage(Long orderId, BigDecimal mileage) {
        try {
            // 查询订单
            DriverVehicleOrder order = this.getById(orderId);
            if (order == null) {
                log.error("订单不存在，无法更新行驶里程，订单ID: {}", orderId);
                return false;
            }

            // 更新订单
            DriverVehicleOrder updateOrder = new DriverVehicleOrder();
            updateOrder.setId(orderId);
            updateOrder.setDrivingMileage(mileage);
            updateOrder.setUpdateTime(LocalDateTime.now());

            boolean result = this.updateById(updateOrder);
            if (result) {
                log.debug("更新订单行驶里程成功，订单ID: {}, 行驶里程: {}", orderId, mileage);
            } else {
                log.error("更新订单行驶里程失败，订单ID: {}", orderId);
            }
            return result;
        } catch (Exception e) {
            log.error("更新订单行驶里程异常，订单ID: {}, 错误: {}", orderId, e.getMessage(), e);
            return false;
        }
    }

    @Override
    public boolean updateMileage(Long orderId, BigDecimal mileage) {
        try {
            // 查询订单
            DriverVehicleOrder order = this.getById(orderId);
            if (order == null) {
                log.error("订单不存在，无法更新里程数，订单ID: {}", orderId);
                return false;
            }

            // 计算新的mileMeterTotal（累加）
            BigDecimal currentMileMeter = order.getMileMeterTotal() != null ? order.getMileMeterTotal() : BigDecimal.ZERO;
            BigDecimal newMileMeter = currentMileMeter.add(mileage);

            // 计算新的drivingMileage（累加）
            BigDecimal currentDrivingMileage = order.getDrivingMileage() != null ? order.getDrivingMileage() : BigDecimal.ZERO;
            BigDecimal newDrivingMileage = currentDrivingMileage.add(mileage);

            // 更新订单（同时更新mileMeterTotal和drivingMileage，都是累加）
            DriverVehicleOrder updateOrder = new DriverVehicleOrder();
            updateOrder.setId(orderId);
            updateOrder.setMileMeterTotal(newMileMeter);
            updateOrder.setDrivingMileage(newDrivingMileage);
            updateOrder.setUpdateTime(LocalDateTime.now());

            boolean result = this.updateById(updateOrder);
            if (result) {
                log.debug("更新订单里程数成功，订单ID: {}, 里程: {}, 总里程: {}", orderId, mileage, newMileMeter);
            } else {
                log.error("更新订单里程数失败，订单ID: {}", orderId);
            }
            return result;
        } catch (Exception e) {
            log.error("更新订单里程数异常，订单ID: {}, 错误: {}", orderId, e.getMessage(), e);
            return false;
        }
    }

    @Override
    public int countMonthlyShifts(Long driverId, String yearMonth) {
        try {
            // 获取月份的开始和结束日期
            String startDate = yearMonth.substring(0, 4) + "-" + yearMonth.substring(4) + "-01";
            String endDate = getNextMonthFirstDay(yearMonth);

            // 查询该司机该月的所有订单
            List<DriverVehicleOrder> orders = lambdaQuery()
                    .eq(DriverVehicleOrder::getDriverId, driverId)
                    .ge(DriverVehicleOrder::getCreateTime, LocalDateTime.parse(startDate + " 00:00:00", DATE_TIME_FORMATTER))
                    .lt(DriverVehicleOrder::getCreateTime, LocalDateTime.parse(endDate + " 00:00:00", DATE_TIME_FORMATTER))
                    .list();

            if (orders == null || orders.isEmpty()) {
                return 0;
            }

            // 统计出勤天数（按日期去重）
            // 每天有订单就算出勤一天
            java.util.Set<String> shiftDates = new java.util.HashSet<>();
            for (DriverVehicleOrder order : orders) {
                if (order.getCreateTime() != null) {
                    String dateStr = order.getCreateTime().toLocalDate().toString();
                    shiftDates.add(dateStr);
                }
            }

            log.debug("司机 {} 月份 {} 出勤天数: {}", driverId, yearMonth, shiftDates.size());
            return shiftDates.size();
        } catch (Exception e) {
            log.error("统计司机 {} 月份 {} 出勤天数失败: {}", driverId, yearMonth, e.getMessage(), e);
            return 0;
        }
    }

    @Override
    public int countContinuousAttendanceDays(Long driverId, String yearMonth) {
        try {
            // 获取月份的开始和结束日期
            String startDate = yearMonth.substring(0, 4) + "-" + yearMonth.substring(4) + "-01";
            String endDate = getNextMonthFirstDay(yearMonth);

            // 查询该司机该月的所有订单
            List<DriverVehicleOrder> orders = lambdaQuery()
                    .eq(DriverVehicleOrder::getDriverId, driverId)
                    .ge(DriverVehicleOrder::getCreateTime, LocalDateTime.parse(startDate + " 00:00:00", DATE_TIME_FORMATTER))
                    .lt(DriverVehicleOrder::getCreateTime, LocalDateTime.parse(endDate + " 00:00:00", DATE_TIME_FORMATTER))
                    .orderByAsc(DriverVehicleOrder::getCreateTime)
                    .list();

            if (orders == null || orders.isEmpty()) {
                return 0;
            }

            // 提取所有出勤日期
            java.util.Set<String> shiftDates = new java.util.HashSet<>();
            for (DriverVehicleOrder order : orders) {
                if (order.getCreateTime() != null) {
                    String dateStr = order.getCreateTime().toLocalDate().toString();
                    shiftDates.add(dateStr);
                }
            }

            // 转换为排序后的日期列表
            List<String> sortedDates = new ArrayList<>(shiftDates);
            java.util.Collections.sort(sortedDates);

            // 从月末往前计算连续出勤天数
            if (sortedDates.isEmpty()) {
                return 0;
            }

            // 获取本月最后一天
            String lastDateOfMonth = sortedDates.get(sortedDates.size() - 1);

            // 从最后一天往前计算连续天数
            int continuousDays = 0;
            java.time.LocalDate checkDate = java.time.LocalDate.parse(lastDateOfMonth);

            for (int i = 0; i < sortedDates.size(); i++) {
                String expectedDate = checkDate.minusDays(i).toString();
                if (shiftDates.contains(expectedDate)) {
                    continuousDays++;
                } else {
                    break;
                }
            }

            log.debug("司机 {} 月份 {} 连续出勤天数: {}", driverId, yearMonth, continuousDays);
            return continuousDays;
        } catch (Exception e) {
            log.error("统计司机 {} 月份 {} 连续出勤天数失败: {}", driverId, yearMonth, e.getMessage(), e);
            return 0;
        }
    }

    /**
     * 获取下月第一天
     */
    private String getNextMonthFirstDay(String yearMonth) {
        try {
            int year = Integer.parseInt(yearMonth.substring(0, 4));
            int month = Integer.parseInt(yearMonth.substring(4, 6));

            if (month == 12) {
                return (year + 1) + "-01-01";
            } else {
                return String.format("%d-%02d-01", year, month + 1);
            }
        } catch (Exception e) {
            log.warn("解析年月失败: {}", yearMonth);
            return yearMonth.substring(0, 4) + "-" + yearMonth.substring(4, 6) + "-31";
        }
    }

    @Override
    public BigDecimal sumMonthlyDrivingMileage(Long driverId, String yearMonth) {
        try {
            // 获取月份的开始和结束日期
            String startDate = yearMonth.substring(0, 4) + "-" + yearMonth.substring(4) + "-01";
            String endDate = getNextMonthFirstDay(yearMonth);

            // 查询该司机该月的所有已完成订单的行驶里程总和
            BigDecimal totalMileage = driverVehicleOrderMapper.selectMonthlyMileage(
                    driverId,
                    LocalDateTime.parse(startDate + " 00:00:00", DATE_TIME_FORMATTER),
                    LocalDateTime.parse(endDate + " 00:00:00", DATE_TIME_FORMATTER));

            log.debug("司机 {} 月份 {} 行驶里程: {}", driverId, yearMonth, totalMileage);
            return totalMileage != null ? totalMileage : BigDecimal.ZERO;
        } catch (Exception e) {
            log.error("统计司机 {} 月份 {} 行驶里程失败: {}", driverId, yearMonth, e.getMessage(), e);
            return BigDecimal.ZERO;
        }
    }

    @Override
    public BigDecimal sumMonthlyPosMoney(Long driverId, String yearMonth) {
        try {
            // 获取月份的开始和结束日期
            String startDate = yearMonth.substring(0, 4) + "-" + yearMonth.substring(4) + "-01";
            String endDate = getNextMonthFirstDay(yearMonth);

            // 查询该司机该月的所有已完成订单的POS打表金额总和
            BigDecimal totalPosMoney = driverVehicleOrderMapper.selectMonthlyPosMoney(
                    driverId,
                    LocalDateTime.parse(startDate + " 00:00:00", DATE_TIME_FORMATTER),
                    LocalDateTime.parse(endDate + " 00:00:00", DATE_TIME_FORMATTER));

            log.debug("司机 {} 月份 {} POS打表金额: {}", driverId, yearMonth, totalPosMoney);
            return totalPosMoney != null ? totalPosMoney : BigDecimal.ZERO;
        } catch (Exception e) {
            log.error("统计司机 {} 月份 {} POS打表金额失败: {}", driverId, yearMonth, e.getMessage(), e);
            return BigDecimal.ZERO;
        }
    }

    @Override
    public Map<String, Object> getCumulativeStatsFromOrders(Long driverId) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 获取累计里程
            BigDecimal totalMileage = driverVehicleOrderMapper.sumTotalMileageByDriverId(driverId);
            result.put("totalMileage", totalMileage != null ? totalMileage : BigDecimal.ZERO);

            // 获取累计POS交易额
            BigDecimal totalPosAmount = driverVehicleOrderMapper.sumTotalPosAmountByDriverId(driverId);
            result.put("totalPosAmount", totalPosAmount != null ? totalPosAmount : BigDecimal.ZERO);

            // 获取总订单数
            Long totalOrderCount = count(new QueryWrapper<DriverVehicleOrder>().eq("driver_id", driverId));
            result.put("totalOrderCount", totalOrderCount);

            return result;
        } catch (Exception e) {
            log.error("获取司机 {} 累计数据失败: {}", driverId, e.getMessage(), e);
            result.put("totalMileage", BigDecimal.ZERO);
            result.put("totalPosAmount", BigDecimal.ZERO);
            result.put("totalOrderCount", 0L);
            return result;
        }
    }

    @Override
    public int countTotalPowerSwapByDriverId(Long driverId) {
        if (driverId == null) {
            return 0;
        }
        try {
            return vehicleChargeMapper.countTotalPowerSwapByDriverId(driverId);
        } catch (Exception e) {
            log.error("统计司机 {} 累计换电次数失败: {}", driverId, e.getMessage(), e);
            return 0;
        }
    }

    @Override
    public int countCompletedOrdersByDriverId(Long driverId) {
        if (driverId == null) {
            return 0;
        }
        try {
            return driverVehicleOrderMapper.countCompletedOrdersByDriverId(driverId);
        } catch (Exception e) {
            log.error("统计司机 {} 累计出勤次数失败: {}", driverId, e.getMessage(), e);
            return 0;
        }
    }

    @Override
    public int countCompletedWorkDaysByDriverId(Long driverId) {
        if (driverId == null) {
            return 0;
        }
        try {
            // 按actual_return_time去重统计
            return driverVehicleOrderMapper.countCompletedWorkDaysByDriverId(driverId);
        } catch (Exception e) {
            log.error("统计司机 {} 累计出勤天数失败: {}", driverId, e.getMessage(), e);
            return 0;
        }
    }

    @Override
    public int countCurrentMonthWorkDaysByDriverId(Long driverId) {
        if (driverId == null) {
            return 0;
        }
        try {
            // 按actual_return_time去重统计当月出勤天数
            return driverVehicleOrderMapper.countCurrentMonthWorkDaysByDriverId(driverId);
        } catch (Exception e) {
            log.error("统计司机 {} 当月出勤天数失败: {}", driverId, e.getMessage(), e);
            return 0;
        }
    }

    @Override
    public boolean updateHasViolation(Long orderId, Integer hasViolation) {
        if (orderId == null) {
            return false;
        }
        try {
            DriverVehicleOrder order = new DriverVehicleOrder();
            order.setId(orderId);
            order.setHasViolation(hasViolation);
            return updateById(order);
        } catch (Exception e) {
            log.error("更新订单 {} hasViolation失败: {}", orderId, e.getMessage(), e);
            return false;
        }
    }

    @Override
    public Map<String, Object> getDailyStatsByDriverId(Long driverId, LocalDateTime startTime, LocalDateTime endTime) {
        if (driverId == null || startTime == null || endTime == null) {
            return null;
        }
        try {
            Map<String, Object> result = driverVehicleOrderMapper.selectDailyStatsByDriverId(driverId, startTime, endTime);
            if (result == null) {
                result = new HashMap<>();
                result.put("orderCount", 0);
                result.put("totalMileage", BigDecimal.ZERO);
                result.put("totalPosAmount", BigDecimal.ZERO);
            }
            return result;
        } catch (Exception e) {
            log.error("获取司机 {} 指定时间范围订单统计失败: {}", driverId, e.getMessage(), e);
            return null;
        }
    }

    @Override
    public Integer lastMonthOrderCount(Long driverId) {
        return driverVehicleOrderMapper.lastMonthOrderCount(driverId);
    }

    @Override
    public Integer currentMonthOrderCount(Long driverId) {
        return driverVehicleOrderMapper.currentMonthOrderCount(driverId);
    }

    @Override
    public DriverLatestOrderResponse getLatestOrder(Long driverId) {
        return driverVehicleOrderMapper.selectLatestOrderByDriverId(driverId);
    }

    @Override
    public DriverLatestOrderResponse getLastOrderByPlate(String licensePlate) {
        return driverVehicleOrderMapper.selectLastOrderByLicensePlate(licensePlate);
    }

    @Override
    public IPage<AdminOrderResponse> getAdminOrderPageList(Page<DriverVehicleOrder> page, OrderPageParamDTO pageDTO) {
        return driverVehicleOrderMapper.selectAdminOrderPageList(page, pageDTO);
    }

    @Override
    public List<Map<String, Object>> getOrderListForExport(OrderPageParamDTO pageDTO) {
        return driverVehicleOrderMapper.selectListForExport(pageDTO);
    }

    @Override
    public Map<String, Object> getOrderStatsByDateRange(String startDate, String endDate) {
        return driverVehicleOrderMapper.selectOrderStatsByDateRange(startDate, endDate);
    }

    @Override
    public Map<String, Object> getOrderStatsTotal() {
        return driverVehicleOrderMapper.selectOrderStatsTotal();
    }

    @Override
    public Long getActiveDriverCountByDateRange(String startDate, String endDate) {
        return driverVehicleOrderMapper.selectActiveDriverCountByDateRange(startDate, endDate);
    }

    @Override
    public Map<String, Object> batchCreateOrders(List<Map<String, Object>> orderList) {
        Map<String, Object> result = new HashMap<>();
        List<Long> successIds = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        for (Map<String, Object> orderData : orderList) {
            try {
                Long driverId = (Long) orderData.get("driverId");
                Long vehicleId = (Long) orderData.get("vehicleId");
                LocalDateTime actualPickupTime = (LocalDateTime) orderData.get("actualPickupTime");
                LocalDateTime actualReturnTime = (LocalDateTime) orderData.get("actualReturnTime");

                // 校验司机是否存在
                DriverUser driver = driverUserService.getById(driverId);
                if (driver == null) {
                    errors.add("司机ID " + driverId + " 不存在");
                    continue;
                }

                // 校验车辆是否存在
                VehicleHonqi vehicle = vehicleService.getById(vehicleId);
                if (vehicle == null) {
                    errors.add("车辆ID " + vehicleId + " 不存在");
                    continue;
                }

                // 校验时间重复：检查该司机在该时间区间内是否有重叠订单
                List<DriverVehicleOrder> overlappingOrders = driverVehicleOrderMapper.selectOverlappingOrders(
                        driverId, actualPickupTime, actualReturnTime);
                if (!overlappingOrders.isEmpty()) {
                    errors.add("司机ID " + driverId + " 在 " + actualPickupTime + " ~ " + actualReturnTime + " 时间段内已有订单");
                    continue;
                }

                // 创建订单
                DriverVehicleOrder order = new DriverVehicleOrder();
                order.setDriverId(driverId);
                order.setVehicleId(vehicleId);
                order.setActualPickupTime(actualPickupTime);
                order.setActualReturnTime(actualReturnTime);
                order.setOrderStatus(0); // 默认为运行中
                order.setRemarks((String) orderData.get("remarks"));
                order.setCreateTime(LocalDateTime.now());
                order.setUpdateTime(LocalDateTime.now());

                driverVehicleOrderMapper.insert(order);
                successIds.add(order.getId());

            } catch (Exception e) {
                errors.add("创建订单失败: " + e.getMessage());
            }
        }

        result.put("successCount", successIds.size());
        result.put("failCount", errors.size());
        result.put("successIds", successIds);
        result.put("errors", errors);
        return result;
    }

    @Override
    public List<Map<String, Object>> listVehiclesByLicensePlate(String licensePlate) {
        return driverVehicleOrderMapper.selectVehiclesByLicensePlate(licensePlate);
    }

}

