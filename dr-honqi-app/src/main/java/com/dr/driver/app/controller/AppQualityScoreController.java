package com.dr.driver.app.controller;

import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.service.dto.QualityScoreConfigDTO;
import com.dr.driver.service.entity.DriverQualityScoreConfig;
import com.dr.driver.service.entity.DriverQualityScoreBonusConfig;
import com.dr.driver.service.service.AppQualityScoreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 质素评分配置 App 端 Controller
 */
@Slf4j
@RestController
@RequestMapping("/quality-score")
@Tag(name = "质素评分")
@RequiredArgsConstructor
public class AppQualityScoreController {

    private final AppQualityScoreService appQualityScoreService;

    @GetMapping("/dimensions")
    @Operation(summary = "获取启用的评分维度列表")
    public AppResult<List<DriverQualityScoreConfig>> getActiveDimensions() {
        List<DriverQualityScoreConfig> dimensions = appQualityScoreService.getActiveDimensions();
        return AppResult.success(dimensions);
    }

    @GetMapping("/all-configs")
    @Operation(summary = "获取所有启用的评分配置")
    public AppResult<List<QualityScoreConfigDTO>> getAllActiveConfigs() {
        List<QualityScoreConfigDTO> result = appQualityScoreService.getAllActiveConfigs();
        return AppResult.success(result);
    }

    @GetMapping("/bonus-configs")
    @Operation(summary = "获取启用的加分配置列表")
    public AppResult<List<DriverQualityScoreBonusConfig>> getActiveBonusConfigs() {
        List<DriverQualityScoreBonusConfig> configs = appQualityScoreService.getActiveBonusConfigs();
        return AppResult.success(configs);
    }

    @GetMapping("/bonus-configs-grouped")
    @Operation(summary = "获取启用的加分配置列表（按维度分组）")
    public AppResult<Map<String, List<DriverQualityScoreBonusConfig>>> getActiveBonusConfigsGrouped() {
        Map<String, List<DriverQualityScoreBonusConfig>> configs = appQualityScoreService.getActiveBonusConfigsGrouped();
        return AppResult.success(configs);
    }
}