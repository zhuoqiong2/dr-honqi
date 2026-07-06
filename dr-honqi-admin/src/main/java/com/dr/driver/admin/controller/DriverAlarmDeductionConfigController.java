package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.admin.dto.AlarmDeductionUpdateDTO;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.service.entity.DriverAlarmDeductionConfig;
import com.dr.driver.service.service.DriverAlarmDeductionConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 报警扣分配置管理 Controller
 */
@Slf4j
@RestController
@RequestMapping("/alarm-deduction-config")
@Tag(name = "后台管理-报警扣分配置")
@RequiredArgsConstructor
public class DriverAlarmDeductionConfigController {

    private final DriverAlarmDeductionConfigService driverAlarmDeductionConfigService;

    @GetMapping("/list")
    @Operation(summary = "获取扣分配置列表")
    @TokenRequired
    @RequirePermission("quality:deduction:list")
    public ApiResult<List<DriverAlarmDeductionConfig>> list() {
        try {
            List<DriverAlarmDeductionConfig> result = driverAlarmDeductionConfigService.getActiveConfigs();
            return ApiResult.success(result);
        } catch (Exception e) {
            log.error("获取扣分配置列表失败", e);
            return ApiResult.fail("获取列表失败");
        }
    }

    @GetMapping("/detail/{id}")
    @Operation(summary = "获取扣分配置详情")
    @TokenRequired
    public ApiResult<DriverAlarmDeductionConfig> detail(@PathVariable Integer id) {
        try {
            DriverAlarmDeductionConfig result = driverAlarmDeductionConfigService.getById(id);
            return result != null ? ApiResult.success(result) : ApiResult.fail("配置不存在");
        } catch (Exception e) {
            log.error("获取扣分配置详情失败", e);
            return ApiResult.fail("获取详情失败");
        }
    }

    // TODO: 新增功能待开放
    // @PostMapping("/add")
    // @Operation(summary = "新增扣分配置")
    // @TokenRequired
    // @RequirePermission("quality:deduction:list")
    // public ApiResult<DriverAlarmDeductionConfig> add(@Validated @RequestBody DriverAlarmDeductionConfig config)

    @PutMapping("/update")
    @Operation(summary = "更新扣分配置（仅允许修改分数和次数）")
    @TokenRequired
    @RequirePermission("quality:deduction:list")
    public ApiResult<DriverAlarmDeductionConfig> update(@Validated @RequestBody AlarmDeductionUpdateDTO dto) {
        try {
            DriverAlarmDeductionConfig existing = driverAlarmDeductionConfigService.getById(dto.getId());
            if (existing == null) {
                return ApiResult.fail("配置不存在");
            }
            // 只允许修改扣分分值和最大次数
            if (dto.getDeductionScore() != null) {
                existing.setDeductionScore(dto.getDeductionScore());
            }
            if (dto.getMaxDeductionCount() != null) {
                existing.setMaxDeductionCount(dto.getMaxDeductionCount());
            }
            boolean result = driverAlarmDeductionConfigService.updateById(existing);
            return result ? ApiResult.success(existing) : ApiResult.fail("更新失败");
        } catch (Exception e) {
            log.error("更新扣分配置失败", e);
            return ApiResult.fail("更新失败");
        }
    }

    // TODO: 删除功能待开放
    // @DeleteMapping("/delete/{id}")
    // @Operation(summary = "删除扣分配置")
    // @TokenRequired
    // @RequirePermission("quality:deduction:list")
    // public ApiResult<Object> delete(@PathVariable Integer id)
}