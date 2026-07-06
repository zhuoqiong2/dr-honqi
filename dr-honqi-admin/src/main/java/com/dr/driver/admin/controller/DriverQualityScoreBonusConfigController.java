package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.admin.dto.QualityBonusUpdateDTO;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.service.entity.DriverQualityScoreBonusConfig;
import com.dr.driver.service.service.DriverQualityScoreBonusConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 质素加分配置管理 Controller
 */
@Slf4j
@RestController
@RequestMapping("/quality-bonus")
@Tag(name = "后台管理-质素加分配置")
@RequiredArgsConstructor
public class DriverQualityScoreBonusConfigController {

    private final DriverQualityScoreBonusConfigService driverQualityScoreBonusConfigService;

    @GetMapping("/list")
    @Operation(summary = "获取质素加分配置列表")
    @TokenRequired
    @RequirePermission("quality:bonus:list")
    public ApiResult<List<DriverQualityScoreBonusConfig>> list() {
        try {
            List<DriverQualityScoreBonusConfig> result = driverQualityScoreBonusConfigService.getActiveConfigs();
            return ApiResult.success(result);
        } catch (Exception e) {
            log.error("获取质素加分配置列表失败", e);
            return ApiResult.fail("获取列表失败");
        }
    }

    @PutMapping("/update")
    @Operation(summary = "更新质素加分配置")
    @TokenRequired
    @RequirePermission("quality:bonus:list")
    public ApiResult<DriverQualityScoreBonusConfig> update(@Validated @RequestBody QualityBonusUpdateDTO dto) {
        try {
            DriverQualityScoreBonusConfig existing = driverQualityScoreBonusConfigService.getById(dto.getId());
            if (existing == null) {
                return ApiResult.fail("配置不存在");
            }
            if (dto.getBonusScore() != null) {
                existing.setBonusScore(dto.getBonusScore());
            }
            if (dto.getMaxBonusCount() != null) {
                existing.setMaxBonusCount(dto.getMaxBonusCount());
            }
            if (dto.getMaxBonusScore() != null) {
                existing.setMaxBonusScore(dto.getMaxBonusScore());
            }
            boolean result = driverQualityScoreBonusConfigService.updateById(existing);
            return result ? ApiResult.success(existing) : ApiResult.fail("更新失败");
        } catch (Exception e) {
            log.error("更新质素加分配置失败", e);
            return ApiResult.fail("更新失败");
        }
    }
}