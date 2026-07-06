package com.dr.driver.admin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.admin.dto.RwbConfigPageDTO;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.util.PageUtil;
import com.dr.driver.service.entity.DriverRwbCalcRuleConfig;
import com.dr.driver.service.service.AdminRwbConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * RWB计算规则配置管理 Controller
 */
@Slf4j
@RestController
@RequestMapping("/rwbConfig")
@Tag(name = "后台管理-RWB计算规则配置")
@RequiredArgsConstructor
public class AdminRwbConfigController {

    private final AdminRwbConfigService adminRwbConfigService;

    @PostMapping("/page")
    @Operation(summary = "分页获取RWB计算规则配置列表")
    @RequirePermission("rwb:config:list")
    public ApiResult<IPage<DriverRwbCalcRuleConfig>> page(@Validated @RequestBody RwbConfigPageDTO pageDTO) {
        try {
            Page<DriverRwbCalcRuleConfig> page = PageUtil.createPage(pageDTO.getPage(), pageDTO.getPageSize());
            IPage<DriverRwbCalcRuleConfig> result = adminRwbConfigService.page(page);
            return ApiResult.success(result);
        } catch (Exception e) {
            log.error("分页获取RWB计算规则配置列表失败", e);
            return ApiResult.fail("获取分页列表失败");
        }
    }

    @GetMapping("/get/{id}")
    @Operation(summary = "根据ID获取RWB计算规则配置")
    public ApiResult<DriverRwbCalcRuleConfig> get(@PathVariable Integer id) {
        try {
            DriverRwbCalcRuleConfig result = adminRwbConfigService.getById(id);
            return ApiResult.success(result);
        } catch (Exception e) {
            log.error("根据ID获取RWB计算规则配置失败", e);
            return ApiResult.fail("获取配置失败");
        }
    }

    @PostMapping("/add")
    @Operation(summary = "新增RWB计算规则配置")
    public ApiResult<?> add(@Validated @RequestBody DriverRwbCalcRuleConfig config) {
        try {
            boolean result = adminRwbConfigService.save(config);
            return result ? ApiResult.success() : ApiResult.fail("新增失败");
        } catch (Exception e) {
            log.error("新增RWB计算规则配置失败", e);
            return ApiResult.fail("新增失败");
        }
    }

    @PutMapping("/update")
    @Operation(summary = "更新RWB计算规则配置")
    public ApiResult<?> update(@Validated @RequestBody DriverRwbCalcRuleConfig config) {
        try {
            boolean result = adminRwbConfigService.updateById(config);
            return result ? ApiResult.success() : ApiResult.fail("更新失败");
        } catch (Exception e) {
            log.error("更新RWB计算规则配置失败", e);
            return ApiResult.fail("更新失败");
        }
    }

    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除RWB计算规则配置")
    public ApiResult<?> delete(@PathVariable Integer id) {
        try {
            boolean result = adminRwbConfigService.removeById(id);
            return result ? ApiResult.success() : ApiResult.fail("删除失败");
        } catch (Exception e) {
            log.error("删除RWB计算规则配置失败", e);
            return ApiResult.fail("删除失败");
        }
    }

    @GetMapping("/options")
    @Operation(summary = "获取RWB计算规则配置下拉列表")
    public ApiResult<List<Map<String, Object>>> options() {
        try {
            List<DriverRwbCalcRuleConfig> configs = adminRwbConfigService.list();
            List<Map<String, Object>> options = configs.stream()
                    .map(config -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("id", config.getId());
                        map.put("name", config.getRuleName());
                        return map;
                    })
                    .collect(Collectors.toList());
            return ApiResult.success(options);
        } catch (Exception e) {
            log.error("获取RWB计算规则配置下拉列表失败", e);
            return ApiResult.fail("获取下拉列表失败");
        }
    }

}
