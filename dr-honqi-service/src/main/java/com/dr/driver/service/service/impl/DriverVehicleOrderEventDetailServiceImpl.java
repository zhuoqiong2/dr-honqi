package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.clients.iots.model.request.IoTSBusinessDetailRequest;
import com.dr.driver.common.clients.iots.model.response.IoTSBusinessDetailResponse;
import com.dr.driver.common.clients.dragonrisehk.model.request.AppHistoricalDataRequest;
import com.dr.driver.common.clients.dragonrisehk.model.response.AppHistoricalDataResponse;
import com.dr.driver.common.clients.dragonrisehk.strategy.AppHistoricalDataStrategy;
import com.dr.driver.common.clients.iots.strategy.IoTSBusinessDetailStrategy;
import com.dr.driver.service.entity.DriverLevelConfig;
import com.dr.driver.service.entity.DriverRwbCalcRuleConfig;
import com.dr.driver.service.entity.DriverVehicleOrder;
import com.dr.driver.service.entity.DriverVehicleOrderEventDetail;
import com.dr.driver.service.entity.Vehicle;
import com.dr.driver.service.mapper.DriverVehicleOrderEventDetailMapper;
import com.dr.driver.service.mapper.DriverVehicleOrderMapper;
import com.dr.driver.service.schedule.util.TokenUtil;
import com.dr.driver.service.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 订单事件详情服务实现
 *
 * @author lizhuoqiong
 * @since 2026-05-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverVehicleOrderEventDetailServiceImpl extends ServiceImpl<DriverVehicleOrderEventDetailMapper, DriverVehicleOrderEventDetail>
        implements DriverVehicleOrderEventDetailService {

    private final DriverVehicleOrderEventDetailMapper driverVehicleOrderEventDetailMapper;
    private final DriverVehicleOrderMapper driverVehicleOrderMapper;
    private final DriverVehicleOrderService driverVehicleOrderService;
    private final VehicleService vehicleService;
    private final DriverRwbCalcRuleConfigService rwbCalcRuleConfigService;
    private final DriverLevelConfigService levelConfigService;
    private final DriverUserService driverUserService;
    private final IoTSBusinessDetailStrategy ioTSBusinessDetailStrategy;
    private final AppHistoricalDataStrategy appHistoricalDataStrategy;
    private final TokenUtil tokenUtil;

    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // 默认配置值
    private static final BigDecimal DEFAULT_MILEAGE_RWB_RATE = new BigDecimal("0.30"); // 基础单位里程RWB

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DriverVehicleOrderEventDetail splitOrderMileage(Long orderId, LocalDate splitDate) {
        try {
            // 1. 获取订单信息
            DriverVehicleOrder order = driverVehicleOrderMapper.selectById(orderId);
            if (order == null) {
                log.warn("订单 {} 不存在，跳过", orderId);
                return null;
            }

            // 检查是否已经结单
            if (order.getOrderStatus() != null && order.getOrderStatus() == 1) {
                log.info("订单 {} 已结单，不再分割", orderId);
                return null;
            }

            // 检查 actualPickupTime
            if (order.getActualPickupTime() == null) {
                log.warn("订单 {} 实际取车时间为空，跳过", orderId);
                return null;
            }

            // 2. 检查是否已存在当天的分割记录，存在则完全跳过
            DriverVehicleOrderEventDetail existingSplit = driverVehicleOrderEventDetailMapper.selectByOrderIdAndSplitDate(orderId, splitDate);
            if (existingSplit != null) {
                log.info("订单 {} 日期 {} 已存在分割记录，跳过", orderId, splitDate);
                return existingSplit;
            }

            // 3. 获取开始时间和结束时间
            LocalDateTime startTime;
            LocalDateTime endTime;

            // 获取上次切割时间
            LocalDateTime lastSplitTime = order.getLastSplitTime();
            LocalDate pickupDate = order.getActualPickupTime().toLocalDate();
            LocalDate returnDate = order.getActualReturnTime() != null ? order.getActualReturnTime().toLocalDate() : null;

            // 用于记录的实际分割日期
            LocalDate actualSplitDate;

            // 判断是否首次分割
            if (lastSplitTime == null) {
                // 首次分割：从actualPickupTime到取车当天结束
                // 只处理从取车时刻到取车当天23:59:59，不跨越多天
                actualSplitDate = pickupDate;
                startTime = order.getActualPickupTime();
                // 如果已还车，还车时间就是结束时间
                if (returnDate != null && returnDate.equals(pickupDate)) {
                    endTime = order.getActualReturnTime();
                } else {
                    endTime = pickupDate.atTime(23, 59, 59);
                }
            } else {
                // 非首次分割：从lastSplitTime开始，计算需要分割的日期范围
                LocalDate lastSplitDate = lastSplitTime.toLocalDate();

                // 确定结束日期：如果已还车用还车日期，否则用splitDate
                LocalDate endSplitDate = (returnDate != null && !returnDate.isAfter(splitDate)) ? returnDate : splitDate;

                // 如果需要分割的日期范围跨越多天，需要逐天处理
                // endSplitDate 不早于 lastSplitDate 时就需要处理（包括同一天的情况）
                if (!endSplitDate.isBefore(lastSplitDate)) {
                    // 每次只分割一天：从lastSplitDate开始
                    actualSplitDate = lastSplitDate;
                    startTime = actualSplitDate.atTime(0, 0, 0);
                    // 如果是还车日，使用实际还车时间；否则使用当天结束时间
                    if (returnDate != null && returnDate.equals(actualSplitDate)) {
                        endTime = order.getActualReturnTime();
                    } else {
                        endTime = actualSplitDate.atTime(23, 59, 59);
                    }
                } else {
                    // 已分割完毕，无需再分割
                    log.info("订单 {} 从 {} 到 {} 已全部分割完成，跳过", orderId, lastSplitTime, endSplitDate);
                    return null;
                }
            }

            // 4. 如果结束时间 <= 开始时间，说明没有新里程，跳过
            if (endTime.isBefore(startTime) || endTime.isEqual(startTime)) {
                log.info("订单 {} 结束时间 {} <= 开始时间 {}，跳过分割", orderId, endTime, startTime);
                return null;
            }

            // 5. 调用IoT接口获取里程和POS数据
            MileageAndPos mileageAndPos = calculateMileageAndPos(order.getVehicleId(), startTime, endTime);
            BigDecimal mileage = mileageAndPos.getMileage();
            if (mileage == null) {
                mileage = BigDecimal.ZERO;
            }
            // 里程为0也插入记录（用于统计出勤）

            // 6. 检查是否已存在重复数据，存在则跳过
            DriverVehicleOrderEventDetail existingRecord = driverVehicleOrderEventDetailMapper.selectByOrderIdAndSplitDate(orderId, actualSplitDate);
            if (existingRecord != null) {
                log.info("订单 {} 日期 {} 记录已存在，跳过分割", orderId, actualSplitDate);
                // 更新 lastSplitTime
                DriverVehicleOrder updateOrderForDup = new DriverVehicleOrder();
                updateOrderForDup.setId(orderId);
                updateOrderForDup.setLastSplitTime(actualSplitDate.plusDays(1).atTime(0, 0, 0));
                driverVehicleOrderMapper.updateById(updateOrderForDup);
                return existingRecord;
            }

            // 7. 创建分割记录（只记录里程，RWB在其他任务中计算）
            DriverVehicleOrderEventDetail split = new DriverVehicleOrderEventDetail();
            split.setOriginalOrderId(orderId);
            split.setDriverId(order.getDriverId());
            split.setVehicleId(order.getVehicleId());
            split.setSplitDate(actualSplitDate);
            split.setStartTime(startTime);
            split.setEndTime(endTime);
            split.setSplitMileage(mileage);
            // 设置POS和现金数据
            split.setPosAmount(mileageAndPos.getPosAmount());
            split.setPosCount(mileageAndPos.getPosCount());
            split.setCashAmount(mileageAndPos.getCashAmount());
            split.setCashCount(mileageAndPos.getCashCount());
            // RWB产出由QUALITY_SCORE、RWB_DAILY_OUTPUT、RWB_SETTLEMENT任务计算
            split.setRwbAmount(BigDecimal.ZERO);
            // 如果未还车（actualReturnTime=null），则是截断
            split.setIsTruncate(order.getActualReturnTime() == null ? 1 : 0);
            split.setPosSettleStatus(0); // POS未结算
            split.setDailySettleStatus(1); // 公里数已结算（已调用IoT接口获取里程）
            split.setCreateTime(LocalDateTime.now());
            split.setUpdateTime(LocalDateTime.now());

            // 8. 插入分割记录
            driverVehicleOrderEventDetailMapper.insert(split);

            // 9. 更新订单的 lastSplitTime 和累加 drivingMileage
            DriverVehicleOrder currentOrder = driverVehicleOrderMapper.selectById(orderId);
            BigDecimal currentMileage = currentOrder.getDrivingMileage() != null ? currentOrder.getDrivingMileage() : BigDecimal.ZERO;
            BigDecimal newMileage = currentMileage.add(mileage);
            log.info("订单 {} 当前里程: {}, 新增里程: {}, 累加后: {}", orderId, currentMileage, mileage, newMileage);
            DriverVehicleOrder updateOrder = new DriverVehicleOrder();
            updateOrder.setId(orderId);
            updateOrder.setLastSplitTime(actualSplitDate.plusDays(1).atTime(0, 0, 0));
            updateOrder.setDrivingMileage(newMileage);
            driverVehicleOrderMapper.updateById(updateOrder);

            log.info("订单 {} 日期 {} 分割完成，里程: {}, POS金额: {}, POS笔数: {}, 现金金额: {}, 现金笔数: {}, 累计里程: {}",
                    orderId, actualSplitDate, mileage, mileageAndPos.getPosAmount(), mileageAndPos.getPosCount(),
                    mileageAndPos.getCashAmount(), mileageAndPos.getCashCount(), currentMileage.add(mileage));

            return split;
        } catch (Exception e) {
            log.error("分割订单 {} 里程失败: {}", orderId, e.getMessage(), e);
            return null;
        }
    }

    @Override
    public BigDecimal calculateSplitMileage(Long vehicleId, LocalDateTime startTime, LocalDateTime endTime) {
        try {
            // 获取车牌号
            String licensePlate = getLicensePlateByVehicleId(vehicleId);
            if (licensePlate == null) {
                log.warn("车辆 {} 车牌号为空", vehicleId);
                return BigDecimal.ZERO;
            }

            // 构建请求参数 - 使用AppHistoricalDataStrategy
            AppHistoricalDataRequest request = new AppHistoricalDataRequest();
            request.setPlate(licensePlate);
            request.setStartTime(startTime.format(FORMATTER));
            request.setEndTime(endTime.format(FORMATTER));

            // 调用历史轨迹接口
            CommonResponse<AppHistoricalDataResponse> response = appHistoricalDataStrategy.invoke(request);
            if (response == null || !response.isSuccess() || response.getData() == null
                    || response.getData().getResultMessage() == null
                    || response.getData().getResultMessage().getData() == null
                    || response.getData().getResultMessage().getData().isEmpty()) {
                log.warn("调用历史轨迹接口失败或无数据: vehicleId={}, startTime={}, endTime={}",
                        vehicleId, startTime, endTime);
                return BigDecimal.ZERO;
            }

            // 从TripData列表汇总里程
            BigDecimal totalMileage = BigDecimal.ZERO;
            for (AppHistoricalDataResponse.TripData tripData : response.getData().getResultMessage().getData()) {
                if (tripData.getD_km() != null && !tripData.getD_km().isEmpty()) {
                    totalMileage = totalMileage.add(BigDecimal.valueOf(Double.parseDouble(tripData.getD_km())));
                }
            }

            log.info("获取车辆 {} 时间段 {} ~ {} 的里程: {}",
                    licensePlate, startTime, endTime, totalMileage);

            return totalMileage;
        } catch (Exception e) {
            log.error("计算里程失败: vehicleId={}, startTime={}, endTime={}, error={}",
                    vehicleId, startTime, endTime, e.getMessage(), e);
            return BigDecimal.ZERO;
        }
    }

    @Override
    public MileageAndPos calculateMileageAndPos(Long vehicleId, LocalDateTime startTime, LocalDateTime endTime) {
        try {
            // 获取车牌号
            String licensePlate = getLicensePlateByVehicleId(vehicleId);
            if (licensePlate == null) {
                log.warn("车辆 {} 车牌号为空", vehicleId);
                return new MileageAndPos(BigDecimal.ZERO, BigDecimal.ZERO, 0, BigDecimal.ZERO, 0);
            }

            // 构建请求参数 - 使用AppHistoricalDataStrategy
            AppHistoricalDataRequest request = new AppHistoricalDataRequest();
            request.setPlate(licensePlate);
            request.setStartTime(startTime.format(FORMATTER));
            request.setEndTime(endTime.format(FORMATTER));

            // 调用历史轨迹接口
            CommonResponse<AppHistoricalDataResponse> response = appHistoricalDataStrategy.invoke(request);

            if (response == null || !response.isSuccess() || response.getData() == null
                    || response.getData().getResultMessage() == null
                    || response.getData().getResultMessage().getData() == null
                    || response.getData().getResultMessage().getData().isEmpty()) {
                log.warn("调用历史轨迹接口失败或无数据: vehicleId={}, startTime={}, endTime={}",
                        vehicleId, startTime, endTime);
                return new MileageAndPos(BigDecimal.ZERO, BigDecimal.ZERO, 0, BigDecimal.ZERO, 0);
            }

            // 从TripData列表汇总里程
            BigDecimal totalMileage = BigDecimal.ZERO;
            for (AppHistoricalDataResponse.TripData tripData : response.getData().getResultMessage().getData()) {
                if (tripData.getD_km() != null && !tripData.getD_km().isEmpty()) {
                    totalMileage = totalMileage.add(BigDecimal.valueOf(Double.parseDouble(tripData.getD_km())));
                }
            }

            log.info("获取车辆 {} 时间段 {} ~ {} 的里程: {}",
                    licensePlate, startTime, endTime, totalMileage);

            // 历史轨迹接口不返回POS和现金数据，都设为0
            return new MileageAndPos(totalMileage, BigDecimal.ZERO, 0, BigDecimal.ZERO, 0);
        } catch (Exception e) {
            log.error("计算里程失败: vehicleId={}, startTime={}, endTime={}, error={}",
                    vehicleId, startTime, endTime, e.getMessage(), e);
            return new MileageAndPos(BigDecimal.ZERO, BigDecimal.ZERO, 0, BigDecimal.ZERO, 0);
        }
    }

    @Override
    public BigDecimal calculateRwbAmount(Long orderId, Long driverId, BigDecimal mileage) {
        if (mileage == null || mileage.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        try {
            // 1. 获取司机等级配置
            com.dr.driver.service.entity.DriverUser driver = driverUserService.getById(driverId);
            if (driver == null) {
                return BigDecimal.ZERO;
            }

            // 2. 获取等级配置中的等级倍率
            DriverLevelConfig levelConfig = levelConfigService.getByLevel(driver.getLevel());

            return getBigDecimal(mileage, levelConfig);
        } catch (Exception e) {
            log.error("计算RWB产出失败: orderId={}, driverId={}, mileage={}, error={}",
                    orderId, driverId, mileage, e.getMessage(), e);
            return BigDecimal.ZERO;
        }
    }

    private BigDecimal getBigDecimal(BigDecimal mileage, DriverLevelConfig levelConfig) {
        BigDecimal levelMultiplier = levelConfig != null && levelConfig.getLevelMultiplier() != null
                ? levelConfig.getLevelMultiplier()
                : new BigDecimal("1.00");

        // 3. 获取质素系数（默认1.0）
        BigDecimal qualityCoefficient = new BigDecimal("1.00");

        // 4. 获取单位里程RWB
        DriverRwbCalcRuleConfig ruleConfig = rwbCalcRuleConfigService.getActiveRule();
        BigDecimal mileageRwbRate = ruleConfig != null && ruleConfig.getMileageRwbRate() != null
                ? ruleConfig.getMileageRwbRate()
                : DEFAULT_MILEAGE_RWB_RATE;

        // 5. 计算RWB产出 = 里程 × 单位里程RWB × 等级倍率 × 质素系数
        BigDecimal rwbAmount = mileage.multiply(mileageRwbRate)
                .multiply(levelMultiplier)
                .multiply(qualityCoefficient)
                .setScale(4, RoundingMode.HALF_UP);
        return rwbAmount;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean settleSplitRwb(Long splitId) {
        try {
            DriverVehicleOrderEventDetail split = driverVehicleOrderEventDetailMapper.selectById(splitId);
            if (split == null) {
                log.warn("分割记录 {} 不存在", splitId);
                return false;
            }

            if (split.getDailySettleStatus() != null && split.getDailySettleStatus() == 1) {
                log.info("分割记录 {} 已结算，跳过", splitId);
                return true;
            }

            split.setDailySettleStatus(1);
            split.setUpdateTime(LocalDateTime.now());
            driverVehicleOrderEventDetailMapper.updateById(split);

            log.info("分割记录 {} 结算成功", splitId);
            return true;
        } catch (Exception e) {
            log.error("结算分割记录 {} 失败: {}", splitId, e.getMessage(), e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchSettleSplitRwb(List<Long> splitIds) {
        if (splitIds == null || splitIds.isEmpty()) {
            return 0;
        }

        int successCount = 0;
        for (Long splitId : splitIds) {
            if (settleSplitRwb(splitId)) {
                successCount++;
            }
        }

        log.info("批量结算分割记录完成，成功: {}/{}", successCount, splitIds.size());
        return successCount;
    }

    @Override
    public List<DriverVehicleOrderEventDetail> listByOrderId(Long orderId) {
        return lambdaQuery()
                .eq(DriverVehicleOrderEventDetail::getOriginalOrderId, orderId)
                .list();
    }

    @Override
    public List<DriverVehicleOrderEventDetail> listByDriverIdAndDateRange(Long driverId, LocalDate startDate, LocalDate endDate) {
        return lambdaQuery()
                .eq(DriverVehicleOrderEventDetail::getDriverId, driverId)
                .ge(DriverVehicleOrderEventDetail::getSplitDate, startDate)
                .le(DriverVehicleOrderEventDetail::getSplitDate, endDate)
                .orderByAsc(DriverVehicleOrderEventDetail::getSplitDate)
                .list();
    }

    @Override
    public List<DriverVehicleOrderEventDetail> listPendingByDriverIdAndDateRange(Long driverId, LocalDate startDate, LocalDate endDate) {
        return lambdaQuery()
                .eq(DriverVehicleOrderEventDetail::getDriverId, driverId)
                .eq(DriverVehicleOrderEventDetail::getDailySettleStatus, 0)
                .ge(DriverVehicleOrderEventDetail::getSplitDate, startDate)
                .le(DriverVehicleOrderEventDetail::getSplitDate, endDate)
                .orderByAsc(DriverVehicleOrderEventDetail::getSplitDate)
                .list();
    }

    @Override
    public boolean updateLastSplitTime(Long orderId, LocalDateTime lastSplitTime) {
        DriverVehicleOrder updateOrder = new DriverVehicleOrder();
        updateOrder.setId(orderId);
        updateOrder.setLastSplitTime(lastSplitTime);
        return driverVehicleOrderMapper.updateById(updateOrder) > 0;
    }

    /**
     * 根据车辆ID获取车牌号
     */
    private String getLicensePlateByVehicleId(Long vehicleId) {
        try {
            Vehicle vehicle = vehicleService.getById(vehicleId);
            return vehicle != null ? vehicle.getLicensePlate() : null;
        } catch (Exception e) {
            log.error("获取车辆 {} 车牌号失败: {}", vehicleId, e.getMessage(), e);
            return null;
        }
    }
}