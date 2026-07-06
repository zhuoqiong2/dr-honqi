package com.dr.honqi.service.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.honqi.common.clients.CommonResponse;
import com.dr.honqi.common.common.constant.ApiConstant;
import com.dr.honqi.common.common.constant.RedissonDistributedConstant;
import com.dr.honqi.common.common.dto.request.app.AppNfcClockRequest;
import com.dr.honqi.common.common.dto.request.app.AppResult;
import com.dr.honqi.common.common.dto.response.app.NfcRecordResponse;
import com.dr.honqi.common.common.enums.ResultCodeEnum;
import com.dr.honqi.common.common.util.RedissonLuaDistributedLockUtil;
import com.dr.honqi.common.clients.dragonrisehk.model.request.AppNtcVidRequest;
import com.dr.honqi.common.clients.dragonrisehk.model.response.AppNtcVidResponse;
import com.dr.honqi.common.clients.dragonrisehk.strategy.AppNtcVidStrategy;
import com.dr.honqi.service.entity.DriverNfcRecord;
import com.dr.honqi.service.entity.DriverVehicleOrder;
import com.dr.honqi.service.entity.VehicleHonqi;
import com.dr.honqi.service.mapper.DriverNfcRecordMapper;
import com.dr.honqi.service.mapper.DriverVehicleOrderMapper;
import com.dr.honqi.service.service.DriverNfcClockService;
import com.dr.honqi.service.service.DriverVehicleOrderService;
import com.dr.honqi.service.service.VehicleHonqiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * NFC打卡Service实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverNfcClockServiceImpl implements DriverNfcClockService {

    private final AppNtcVidStrategy appNtcVidStrategy;
    private final DriverNfcRecordMapper driverNfcRecordMapper;
    private final VehicleHonqiService vehicleService;
    private final DriverVehicleOrderService driverVehicleOrderService;
    private final DriverVehicleOrderMapper driverVehicleOrderMapper;
    private final RedissonLuaDistributedLockUtil redissonLockUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppResult<Void> clockIn(Long driverId, AppNfcClockRequest request) {
        String nfcNo = request.getNfcNo();
        Integer clockType = request.getClockType();

        // 验证clockType
        if (clockType == null || (clockType != 0 && clockType != 1)) {
            return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "打卡類型錯誤");
        }

        // 1. 通过hash调用AppNtcVidStrategy获取VID
        AppNtcVidRequest ntcVidRequest = new AppNtcVidRequest();
        ntcVidRequest.setNfcNo(nfcNo);
        CommonResponse<AppNtcVidResponse> response = appNtcVidStrategy.invoke(ntcVidRequest);

        if (response.getCode() != ApiConstant.SUCCESS_CODE || response.getData() == null) {
            return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "無效的hash或VID不存在");
        }

        AppNtcVidResponse ntcVid = response.getData();
        String vid = ntcVid.getVid();

        if (vid == null || vid.isEmpty()) {
            return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "VID不存在");
        }

        // 获取车辆信息
        VehicleHonqi vehicle = vehicleService.lambdaQuery()
                .eq(VehicleHonqi::getLicensePlate, vid)
                .one();

        if (vehicle == null) {
            return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "車輛不存在");
        }

        // 使用Redis分布式锁，按司机ID+车辆ID组合加锁（防止同一司机并发操作）
        String lockKey = String.format(RedissonDistributedConstant.NFC_CLOCK_LOCK_KEY, driverId, vehicle.getId());
        RLock lock = redissonLockUtil.tryLock(lockKey, 10, 30, TimeUnit.SECONDS);
        if (lock == null) {
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR.getCode(), "系統繁忙，請稍後重試");
        }

        try {
            LocalDateTime now = LocalDateTime.now();

            // 2. 记录到driver_nfc_record表（每次打卡都记录，不限制打卡次数）
            DriverNfcRecord nfcRecord = new DriverNfcRecord();
            nfcRecord.setHash(ntcVid.getHash());
            nfcRecord.setVid(vid);
            nfcRecord.setNfcNo(ntcVid.getNfcNo());
            nfcRecord.setValid(ntcVid.getValid());
            nfcRecord.setDriverId(driverId);
            nfcRecord.setClockType(clockType);
            nfcRecord.setActionType(0); // 0-正常扫描上下班
            nfcRecord.setCreateTime(now);
            driverNfcRecordMapper.insert(nfcRecord);

            // 3. 根据类型处理订单
            if (clockType == 0) {
                // 上班：检查是否有运行中的订单
                DriverVehicleOrder runningOrder = driverVehicleOrderMapper.selectRunningOrderByDriverId(driverId);

                // 如果已有运行中的订单，必须是同一辆车才能继续上班
                if (runningOrder != null) {
                    if (!runningOrder.getVehicleId().equals(vehicle.getId())) {
                        // 不是同一辆车，拒绝上班
                        return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "您正在使用其他車輛，無法更換車輛");
                    }
                    // 是同一辆车，先完成当前订单，再创建新订单
                    runningOrder.setOrderStatus(1);
                    runningOrder.setActualReturnTime(now);
                    driverVehicleOrderService.updateById(runningOrder);
                    log.info("司机 {} 同一辆车 {} 订单 {} 已完成", driverId, vid, runningOrder.getId());
                }

                // 检查车辆上一笔运行中的订单（其他司机可能正在使用）
                DriverVehicleOrder lastOrder = driverVehicleOrderMapper.selectLastRunningOrderByVehicleId(vehicle.getId());
                if (lastOrder != null) {
                    // 车辆被其他司机使用，将上个司机强制下班
                    lastOrder.setActualReturnTime(now);
                    lastOrder.setOrderStatus(1); // 已完成
                    driverVehicleOrderService.updateById(lastOrder);

                    // 记录强制下班到nfc记录表
                    DriverNfcRecord forceNfcRecord = new DriverNfcRecord();
                    forceNfcRecord.setHash(ntcVid.getHash());
                    forceNfcRecord.setVid(vid);
                    forceNfcRecord.setNfcNo(ntcVid.getNfcNo());
                    forceNfcRecord.setValid(ntcVid.getValid());
                    forceNfcRecord.setDriverId(lastOrder.getDriverId());
                    forceNfcRecord.setClockType(1); // 下班
                    forceNfcRecord.setActionType(1); // 1-强制下班
                    forceNfcRecord.setCreateTime(now);
                    driverNfcRecordMapper.insert(forceNfcRecord);

                    log.info("车辆 {} 被司机 {} 使用中，强制结束订单 {}，还车时间: {}", vehicle.getId(), lastOrder.getDriverId(), lastOrder.getId(), now);
                }

                // 创建新订单（取车）
                DriverVehicleOrder newOrder = new DriverVehicleOrder();
                newOrder.setDriverId(driverId);
                newOrder.setVehicleId(vehicle.getId());
                newOrder.setOrderNo(generateOrderNo());
                newOrder.setOrderStatus(0); // 运行中
                newOrder.setExpectPickupTime(now);
                newOrder.setActualPickupTime(now);
                newOrder.setExpectReturnTime(now.plusHours(12)); // 默认12小时
                driverVehicleOrderService.save(newOrder);
                log.info("司机 {} 开工创建订单 {}，车辆 {}", driverId, newOrder.getId(), vid);

                return AppResult.success(null, "開工成功");

            } else {
                // 下班：检查司机是否有运行中的订单
                DriverVehicleOrder runningOrder = driverVehicleOrderMapper.selectRunningOrderByDriverId(driverId);
                log.info("司机 {} 查询运行中订单: {}", driverId, runningOrder);
                if (runningOrder == null) {
                    return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "當前沒有開工，無法下班打卡");
                }

                // 验证是否开同一辆车
                if (!runningOrder.getVehicleId().equals(vehicle.getId())) {
                    return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "請用原來的車輛打卡下班");
                }

                // 找到当前运行中的订单并完成
                DriverVehicleOrder currentOrder = driverVehicleOrderMapper.selectRunningOrderByDriverIdAndVehicleId(driverId, vehicle.getId());

                if (currentOrder != null) {
                    currentOrder.setOrderStatus(1); // 已结单
                    currentOrder.setActualReturnTime(now);
                    driverVehicleOrderService.updateById(currentOrder);
                    log.info("司机 {} 收工完成订单 {}，车辆 {}", driverId, currentOrder.getId(), vid);
                } else {
                    return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "當前沒有可下班的訂單");
                }
            }

            return AppResult.success(null, "收工成功");

        } catch (Exception e) {
            log.error("NFC打卡失败: driverId={}, nfcNo={}, clockType={}", driverId, nfcNo, clockType, e);
            throw new RuntimeException("打卡失败: " + e.getMessage(), e);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 生成订单编号
     */
    private String generateOrderNo() {
        return "ORD" + System.currentTimeMillis() + (int) (Math.random() * 1000);
    }

    @Override
    public AppResult<IPage<NfcRecordResponse>> getNfcRecordList(Long driverId, Integer page, Integer size) {
        // 分页查询
        Page<DriverNfcRecord> pageParam = new Page<>(page, size);
        IPage<DriverNfcRecord> recordPage = driverNfcRecordMapper.selectPage(
                pageParam,
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<DriverNfcRecord>()
                        .eq(DriverNfcRecord::getDriverId, driverId)
                        .orderByDesc(DriverNfcRecord::getCreateTime)
        );

        // 转换为响应对象
        IPage<NfcRecordResponse> result = recordPage.convert(this::convertToResponse);

        return AppResult.success(result);
    }

    /**
     * 转换为响应对象
     */
    private NfcRecordResponse convertToResponse(DriverNfcRecord record) {
        NfcRecordResponse response = new NfcRecordResponse();
        response.setId(record.getId());
        response.setHash(record.getHash());
        response.setVid(record.getVid());
        response.setNfcNo(record.getNfcNo());
        response.setValid(record.getValid());
        response.setCreateTime(record.getCreateTime());
        response.setDriverId(record.getDriverId());
        response.setClockType(record.getClockType());
        return response;
    }
}