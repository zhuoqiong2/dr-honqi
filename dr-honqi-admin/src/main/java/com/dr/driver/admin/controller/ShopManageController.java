package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.admin.dto.ShopPageDTO;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.util.PageUtil;
import com.dr.driver.service.entity.VehicleShop;
import com.dr.driver.service.service.VehicleShopService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/business/shop")
@Tag(name = "后台管理-车行管理")
@RequiredArgsConstructor
public class ShopManageController {

    private final VehicleShopService vehicleShopService;

    @PostMapping("/list")
    @Operation(summary = "查询车行列表")
    @TokenRequired
    @RequirePermission("business:shop:list")
    public ApiResult<IPage<VehicleShop>> list(@Validated @RequestBody ShopPageDTO pageDTO) {
        Page<VehicleShop> pageObject = PageUtil.createPage(pageDTO.getPage(), pageDTO.getPageSize());
        
        // 构建查询参数
        Map<String, Object> params = new HashMap<>();
        params.put("shopName", pageDTO.getShopName());
        params.put("status", pageDTO.getStatus());
        params.put("contactPerson", pageDTO.getContactPerson());
        params.put("contactPhone", pageDTO.getContactPhone());
        
        IPage<VehicleShop> pageResult = vehicleShopService.pageWithCondition(pageObject, params);
        return ApiResult.success(pageResult);
    }

    @PostMapping("/add")
    @Operation(summary = "新增车行")
    @TokenRequired
    public ApiResult<Object> add(@Validated @RequestBody VehicleShop shop) {
        boolean success = vehicleShopService.save(shop);
        if (!success) {
            return ApiResult.fail(400, "新增失败");
        }
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("result", "result:0");
        return ApiResult.success(resultMap);
    }

    @PostMapping("/edit")
    @Operation(summary = "编辑车行")
    @TokenRequired
    public ApiResult<Object> edit(@Validated @RequestBody VehicleShop shop) {
        boolean success = vehicleShopService.updateById(shop);
        if (!success) {
            return ApiResult.fail(400, "编辑失败");
        }
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("result", "result:0");
        return ApiResult.success(resultMap);
    }

    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除车行")
    @TokenRequired
    public ApiResult<Object> delete(@Parameter(description = "车行ID") @PathVariable Long id) {
        boolean success = vehicleShopService.removeById(id);
        if (!success) {
            return ApiResult.fail(400, "删除失败");
        }
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("result", "result:0");
        return ApiResult.success(resultMap);
    }

    @GetMapping("/select/list")
    @Operation(summary = "获取车行下拉列表")
    @TokenRequired
    @RequirePermission("business:shop:list")
    public ApiResult<List<Map<String, Object>>> getShopSelectList() {
        List<VehicleShop> shopList = vehicleShopService.lambdaQuery()
                .eq(VehicleShop::getStatus, 1) // 只返回启用状态的车行
                .list();
        
        List<Map<String, Object>> selectList = new ArrayList<>();
        for (VehicleShop shop : shopList) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", shop.getId());
            item.put("shopName", shop.getShopName());
            selectList.add(item);
        }
        
        log.debug("获取车行下拉列表，共{}个车行", selectList.size());
        return ApiResult.success(selectList);
    }
}
