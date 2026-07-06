package com.dr.driver.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.dto.response.app.DriverLevelPromotionConditionResponse;
import com.dr.driver.service.entity.DriverLevelPromotion;
import com.dr.driver.service.mapper.DriverLevelPromotionMapper;
import com.dr.driver.service.service.DriverLevelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 等级晋升配置管理 Controller
 */
@Slf4j
@RestController
@RequestMapping("/driver-level/promotion")
@Tag(name = "后台管理-等级晋升配置")
@RequiredArgsConstructor

public class DriverLevelPromotionController {

    private final DriverLevelPromotionMapper driverLevelPromotionMapper;
    private final DriverLevelService driverLevelService;

    @GetMapping("/list")
    @Operation(summary = "获取等级晋升配置列表")
    @TokenRequired
    @RequirePermission("driver_level:promotion:list")
    public ApiResult<List<DriverLevelPromotion>> list() {
        try {
            List<DriverLevelPromotion> result = driverLevelPromotionMapper.selectList(null);
            return ApiResult.success(result);
        } catch (Exception e) {
            log.error("获取等级晋升配置列表失败", e);
            return ApiResult.fail("获取列表失败");
        }
    }

    @GetMapping("/detail/{id}")
    @Operation(summary = "获取等级晋升配置详情")
    @TokenRequired
    @RequirePermission("driver_level:promotion:list")
    public ApiResult<DriverLevelPromotion> detail(@PathVariable Integer id) {
        try {
            DriverLevelPromotion result = driverLevelPromotionMapper.selectById(id);
            if (result == null) {
                return ApiResult.fail("等级晋升配置不存在");
            }
            return ApiResult.success(result);
        } catch (Exception e) {
            log.error("获取等级晋升配置详情失败", e);
            return ApiResult.fail("获取详情失败");
        }
    }

    @PostMapping("/add")
    @Operation(summary = "新增等级晋升配置")
    @TokenRequired
    @RequirePermission("driver_level:promotion:add")
    public ApiResult<DriverLevelPromotion> add(@RequestBody DriverLevelPromotion config) {
        try {
            config.setCreateTime(java.time.LocalDateTime.now());
            config.setUpdateTime(java.time.LocalDateTime.now());
            int result = driverLevelPromotionMapper.insert(config);
            return result > 0 ? ApiResult.success(config) : ApiResult.fail("新增失败");
        } catch (Exception e) {
            log.error("新增等级晋升配置失败", e);
            return ApiResult.fail("新增失败");
        }
    }

    @PutMapping("/update")
    @Operation(summary = "更新等级晋升配置")
    @TokenRequired
    @RequirePermission("driver_level:promotion:update")
    public ApiResult<DriverLevelPromotion> update(@RequestBody DriverLevelPromotion config) {
        try {
            config.setUpdateTime(java.time.LocalDateTime.now());
            int result = driverLevelPromotionMapper.updateById(config);
            return result > 0 ? ApiResult.success(config) : ApiResult.fail("更新失败");
        } catch (Exception e) {
            log.error("更新等级晋升配置失败", e);
            return ApiResult.fail("更新失败");
        }
    }

    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除等级晋升配置")
    @TokenRequired
    @RequirePermission("driver_level:promotion:delete")
    public ApiResult<Object> delete(@PathVariable Integer id) {
        try {
            int result = driverLevelPromotionMapper.deleteById(id);
            return result > 0 ? ApiResult.success() : ApiResult.fail("删除失败");
        } catch (Exception e) {
            log.error("删除等级晋升配置失败", e);
            return ApiResult.fail("删除失败");
        }
    }
}