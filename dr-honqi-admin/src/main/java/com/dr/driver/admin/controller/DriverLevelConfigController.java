package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.service.entity.DriverLevelConfig;
import com.dr.driver.service.service.DriverLevelConfigService;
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

import java.util.List;

/**
 * 等级配置管理 Controller (包含等级权益配置)
 */
@Slf4j
@RestController
@RequestMapping("/driver-level")
@Tag(name = "后台管理-等级配置")
@RequiredArgsConstructor
public class DriverLevelConfigController {

    private final DriverLevelConfigService driverLevelConfigService;

    @GetMapping("/list")
    @Operation(summary = "获取等级配置列表")
    @TokenRequired
    @RequirePermission("driver_level:config:list")
    public ApiResult<List<DriverLevelConfig>> list() {
        try {
            List<DriverLevelConfig> result = driverLevelConfigService.getAllActiveLevels();
            return ApiResult.success(result);
        } catch (Exception e) {
            log.error("获取等级配置列表失败", e);
            return ApiResult.fail("获取列表失败");
        }
    }

    @GetMapping("/detail/{id}")
    @Operation(summary = "获取等级配置详情")
    @TokenRequired
    @RequirePermission("driver_level:config:list")
    public ApiResult<DriverLevelConfig> detail(@PathVariable Integer id) {
        try {
            DriverLevelConfig result = driverLevelConfigService.getById(id);
            if (result == null) {
                return ApiResult.fail("等级配置不存在");
            }
            return ApiResult.success(result);
        } catch (Exception e) {
            log.error("获取等级配置详情失败", e);
            return ApiResult.fail("获取详情失败");
        }
    }

    @PostMapping("/add")
    @Operation(summary = "新增等级配置")
    @TokenRequired
    @RequirePermission("driver_level:config:add")
    public ApiResult<DriverLevelConfig> add(@RequestBody DriverLevelConfig config) {
        try {
            config.setCreateTime(java.time.LocalDateTime.now());
            config.setUpdateTime(java.time.LocalDateTime.now());
            boolean result = driverLevelConfigService.save(config);
            return result ? ApiResult.success(config) : ApiResult.fail("新增失败");
        } catch (Exception e) {
            log.error("新增等级配置失败", e);
            return ApiResult.fail("新增失败");
        }
    }

    @PutMapping("/update")
    @Operation(summary = "更新等级配置")
    @TokenRequired
    @RequirePermission("driver_level:config:update")
    public ApiResult<DriverLevelConfig> update(@RequestBody DriverLevelConfig config) {
        try {
            config.setUpdateTime(java.time.LocalDateTime.now());
            boolean result = driverLevelConfigService.updateById(config);
            return result ? ApiResult.success(config) : ApiResult.fail("更新失败");
        } catch (Exception e) {
            log.error("更新等级配置失败", e);
            return ApiResult.fail("更新失败");
        }
    }

    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除等级配置")
    @TokenRequired
    @RequirePermission("driver_level:config:delete")
    public ApiResult<Object> delete(@PathVariable Integer id) {
        try {
            boolean result = driverLevelConfigService.removeById(id);
            return result ? ApiResult.success() : ApiResult.fail("删除失败");
        } catch (Exception e) {
            log.error("删除等级配置失败", e);
            return ApiResult.fail("删除失败");
        }
    }
}