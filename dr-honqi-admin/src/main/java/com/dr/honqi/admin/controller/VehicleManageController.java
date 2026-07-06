package com.dr.honqi.admin.controller;

import com.dr.honqi.admin.common.ApiResult;
import com.dr.honqi.admin.dto.VehiclePageDTO;
import com.dr.honqi.common.common.annotation.RequirePermission;
import com.dr.honqi.common.common.annotation.TokenRequired;
import com.dr.honqi.common.common.util.PageUtil;
import com.dr.honqi.service.entity.VehicleHonqi;
import com.dr.honqi.service.service.VehicleHonqiService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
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
@RequestMapping("/vehicle")
@Tag(name = "后台管理-车辆管理")
@RequiredArgsConstructor
public class VehicleManageController {

    private final VehicleHonqiService vehicleService;

    @PostMapping("/list")
    @Operation(summary = "查询车辆列表")
    @TokenRequired
    @RequirePermission("business:vehicle:list")
    public ApiResult<IPage<VehicleHonqi>> list(@Validated @RequestBody VehiclePageDTO pageDTO) {
        Page<VehicleHonqi> pageObject = PageUtil.createPage(pageDTO.getPage(), pageDTO.getPageSize());
        
        // 构建查询参数
        Map<String, Object> params = new HashMap<>();
        params.put("vehicleCode", pageDTO.getVehicleCode());
        params.put("vehicleName", pageDTO.getVehicleName());
        params.put("vehicleStatus", pageDTO.getVehicleStatus());
        params.put("shopId", pageDTO.getShopId());
        
        IPage<VehicleHonqi> pageResult = vehicleService.pageWithCondition(pageObject, params);
        return ApiResult.success(pageResult);
    }

    @GetMapping("/detail")
    @Operation(summary = "查询车辆详情")
    @TokenRequired
    public ApiResult<VehicleHonqi> detail(@Parameter(description = "车辆ID") @RequestParam Long id) {
        VehicleHonqi vehicle = vehicleService.getById(id);
        if (vehicle == null) {
            return ApiResult.fail(400, "车辆不存在");
        }
        return ApiResult.success(vehicle);
    }

    @PostMapping("/create")
    @Operation(summary = "创建车辆")
    @TokenRequired
    public ApiResult<VehicleHonqi> create(@Validated @RequestBody VehicleHonqi vehicle) {
        boolean success = vehicleService.save(vehicle);
        if (!success) {
            return ApiResult.fail(400, "创建失败");
        }
        return ApiResult.success(vehicle);
    }

    @PostMapping("/update")
    @Operation(summary = "更新车辆")
    @TokenRequired
    public ApiResult<VehicleHonqi> update(@Validated @RequestBody VehicleHonqi vehicle) {
        boolean success = vehicleService.updateById(vehicle);
        if (!success) {
            return ApiResult.fail(400, "更新失败");
        }
        return ApiResult.success(vehicle);
    }

    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除车辆")
    @TokenRequired
    public ApiResult<Object> delete(@Parameter(description = "车辆ID") @PathVariable Long id) {
        boolean success = vehicleService.removeById(id);
        if (!success) {
            return ApiResult.fail(400, "删除失败");
        }
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("result", "result:0");
        return ApiResult.success(resultMap);
    }
}
