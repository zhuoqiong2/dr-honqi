package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.admin.dto.ChargingPageDTO;
import com.dr.driver.common.common.util.PageUtil;
import com.dr.driver.service.entity.ChargingStation;
import com.dr.driver.service.service.ChargingStationService;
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
@RequestMapping("/charging")
@Tag(name = "后台管理-充电站管理")
@RequiredArgsConstructor
public class ChargingStationManageController {

    private final ChargingStationService chargingStationService;

    @PostMapping("/list")
    @Operation(summary = "查询充电站列表")
    @TokenRequired
    @RequirePermission("business:charging:list")
    public ApiResult<IPage<ChargingStation>> list(@RequestBody ChargingPageDTO pageDTO) {
        Page<ChargingStation> pageObject = PageUtil.createPage(pageDTO.getPage(), pageDTO.getPageSize());
        IPage<ChargingStation> pageResult = chargingStationService.page(pageObject);
        return ApiResult.success(pageResult);
    }

    @GetMapping("/detail")
    @Operation(summary = "查询充电站详情")
    @TokenRequired
    @RequirePermission("business:charging:list")
    public ApiResult<ChargingStation> detail(@RequestParam Long id) {
        ChargingStation station = chargingStationService.getById(id);
        if (station == null) {
            return ApiResult.fail(400, "充电站不存在");
        }
        return ApiResult.success(station);
    }

    @PostMapping("/create")
    @Operation(summary = "创建充电站")
    @TokenRequired
    public ApiResult<ChargingStation> create(@RequestBody ChargingStation station) {
        boolean success = chargingStationService.save(station);
        if (!success) {
            return ApiResult.fail(400, "创建失败");
        }
        return ApiResult.success(station);
    }

    @PostMapping("/update")
    @Operation(summary = "更新充电站")
    @TokenRequired
    public ApiResult<ChargingStation> update(@RequestBody ChargingStation station) {
        boolean success = chargingStationService.updateById(station);
        if (!success) {
            return ApiResult.fail(400, "更新失败");
        }
        return ApiResult.success(station);
    }

    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除充电站")
    @TokenRequired
    public ApiResult<Object> delete(@Parameter(description = "充电站ID") @PathVariable Long id) {
        boolean success = chargingStationService.removeById(id);
        if (!success) {
            return ApiResult.fail(400, "删除失败");
        }
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("result", "result:0");
        return ApiResult.success(resultMap);
    }
}
