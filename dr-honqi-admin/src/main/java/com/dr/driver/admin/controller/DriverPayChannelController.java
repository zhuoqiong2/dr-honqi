package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.service.entity.DriverPayChannel;
import com.dr.driver.service.service.DriverPayChannelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * <p>
 * 司机支付通道配置管理
 * </p>
 */
@Tag(name = "司机支付通道配置管理")
@RestController
@RequestMapping("/pay-channel")
@RequiredArgsConstructor
public class DriverPayChannelController {

    private final DriverPayChannelService driverPayChannelService;

    @GetMapping("/list")
    @Operation(summary = "获取支付通道列表")
    @TokenRequired
    @RequirePermission("payment:channel:list")
    public ApiResult<List<DriverPayChannel>> list() {
        List<DriverPayChannel> list = driverPayChannelService.list();
        return ApiResult.success(list);
    }

    @GetMapping("/get/{id}")
    @Operation(summary = "根据ID获取支付通道")
    @TokenRequired
    public ApiResult<DriverPayChannel> get(@PathVariable Long id) {
        DriverPayChannel channel = driverPayChannelService.getById(id);
        return ApiResult.success(channel);
    }

    @PostMapping("/save")
    @Operation(summary = "保存支付通道")
    @TokenRequired
    public ApiResult<Boolean> save(@Valid @RequestBody DriverPayChannel channel) {
        boolean result = driverPayChannelService.save(channel);
        return ApiResult.success(result);
    }

    @PutMapping("/update")
    @Operation(summary = "修改支付通道")
    @TokenRequired
    public ApiResult<Boolean> update(@Valid @RequestBody DriverPayChannel channel) {
        boolean result = driverPayChannelService.updateById(channel);
        return ApiResult.success(result);
    }


}
