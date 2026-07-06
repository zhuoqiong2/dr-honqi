package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.admin.dto.DevicePageDTO;
import com.dr.driver.common.common.util.PageUtil;
import com.dr.driver.service.entity.Device;
import com.dr.driver.service.service.DeviceService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/device")
@Tag(name = "后台管理-设备管理")
@RequiredArgsConstructor
public class DeviceManageController {

    private final DeviceService deviceService;

    @PostMapping("/list")
    @Operation(summary = "查询设备列表")
    @TokenRequired
    @RequirePermission("business:device:list")
    public ApiResult<IPage<Device>> list(@RequestBody DevicePageDTO pageDTO) {
        Page<Device> pageObject = PageUtil.createPage(pageDTO.getPage(), pageDTO.getPageSize());
        IPage<Device> pageResult = deviceService.page(pageObject);
        return ApiResult.success(pageResult);
    }

    @GetMapping("/detail")
    @Operation(summary = "查询设备详情")
    @TokenRequired
    public ApiResult<Device> detail(@RequestParam String did) {
        Device device = deviceService.getById(did);
        if (device == null) {
            return ApiResult.fail(400, "设备不存在");
        }
        return ApiResult.success(device);
    }

    @PostMapping("/create")
    @Operation(summary = "创建设备")
    @TokenRequired
    public ApiResult<Device> create(@Validated @RequestBody Device device) {
        boolean success = deviceService.save(device);
        if (!success) {
            return ApiResult.fail(400, "创建失败");
        }
        return ApiResult.success(device);
    }

    @PostMapping("/update")
    @Operation(summary = "更新设备")
    @TokenRequired
    public ApiResult<Device> update(@Validated @RequestBody Device device) {
        boolean success = deviceService.updateById(device);
        if (!success) {
            return ApiResult.fail(400, "更新失败");
        }
        return ApiResult.success(device);
    }

    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除设备")
    @TokenRequired
    public ApiResult<Object> delete(@Parameter(description = "设备ID") @PathVariable Long id) {
        boolean success = deviceService.removeById(id);
        if (!success) {
            return ApiResult.fail(400, "删除失败");
        }
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("result", "result:0");
        return ApiResult.success(resultMap);
    }
}
