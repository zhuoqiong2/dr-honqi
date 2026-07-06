package com.dr.driver.app.controller;

import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.common.dto.request.app.FreeDayBuyRequest;
import com.dr.driver.common.common.dto.response.app.FreeDayBalanceResponse;
import com.dr.driver.common.common.dto.response.app.FreeDayConfigResponse;
import com.dr.driver.common.common.dto.response.app.FreeDayPurchaseResponse;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.service.entity.DriverFreeDayConfig;
import com.dr.driver.service.entity.DriverFreeDayPurchase;
import com.dr.driver.service.service.DriverFreeDayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 免租兑换Controller
 */
@Slf4j
@RestController
@RequestMapping("/freeDay")
@Tag(name = "免租兑换")
@RequiredArgsConstructor
public class AppDriverFreeDayController {

    private final DriverFreeDayService driverFreeDayService;

    @GetMapping("/list")
    @Operation(summary = "获取配置列表")
    public AppResult<List<FreeDayConfigResponse>> getConfigList() {
        List<DriverFreeDayConfig> configs = driverFreeDayService.getActiveConfigs();

        List<FreeDayConfigResponse> result = new ArrayList<>();
        for (DriverFreeDayConfig config : configs) {
            FreeDayConfigResponse item = new FreeDayConfigResponse();
            item.setDayId(config.getDayLevel());
            item.setRwbAmount(config.getRwbAmount().longValue());
            item.setFreeDays(config.getFreeDays());
            item.setTitle(config.getTitle());
            result.add(item);
        }

        return AppResult.success(result);
    }

    @GetMapping("/myPurchases")
    @Operation(summary = "获取用户当月购买记录")
    public AppResult<List<FreeDayPurchaseResponse>> getMyPurchases() {
        Long driverId = AppUserContext.getCurrentUserId();
        String currentMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));

        List<DriverFreeDayPurchase> purchases = driverFreeDayService.getPurchasesByDriverIdAndMonth(driverId, currentMonth);

        List<FreeDayPurchaseResponse> result = new ArrayList<>();
        for (DriverFreeDayPurchase purchase : purchases) {
            FreeDayPurchaseResponse item = new FreeDayPurchaseResponse();
            item.setDayId(purchase.getDayLevel());
            item.setRwbAmount(purchase.getRwbAmount().longValue());
            item.setStatus(purchase.getStatus());
            item.setLicensePlate(purchase.getLicensePlate());
            item.setCreateTime(purchase.getCreateTime());
            result.add(item);
        }

        return AppResult.success(result);
    }

    @GetMapping("/myBalance")
    @Operation(summary = "获取用户可用免租天数")
    public AppResult<FreeDayBalanceResponse> getMyBalance() {
        Long driverId = AppUserContext.getCurrentUserId();

        Integer totalDays = driverFreeDayService.getAvailableDays(driverId);

        FreeDayBalanceResponse response = new FreeDayBalanceResponse();
        response.setAvailableDays(totalDays);

        return AppResult.success(response);
    }

    @PostMapping("/buy")
    @Operation(summary = "购买免租")
    public AppResult<FreeDayConfigResponse> buyFreeDay(
            @Validated @RequestBody FreeDayBuyRequest request) {

        Long driverId = AppUserContext.getCurrentUserId();
        Long configId = request.getConfigId();

        // 获取配置
        DriverFreeDayConfig config = driverFreeDayService.getConfigById(configId);
        if (config == null) {
            return AppResult.fail(ResultCodeEnum.PARAM_ERROR, "商品不存在或已下架");
        }

        // 购买（服务层已实现分布式锁和RWB扣减）
        driverFreeDayService.purchaseFreeDay(driverId, config.getDayLevel());

        FreeDayConfigResponse result = new FreeDayConfigResponse();
        result.setDayId(config.getDayLevel());
        result.setRwbAmount(config.getRwbAmount().longValue());
        result.setFreeDays(config.getFreeDays());
        result.setTitle(config.getTitle());

        return AppResult.success(result);
    }
}