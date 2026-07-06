package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.service.entity.DriverQualityCoefficientConfig;
import com.dr.driver.service.service.DriverQualityCoefficientConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 质素系数配置管理 Controller
 */
@Slf4j
@RestController
@RequestMapping("/quality-coefficient")
@Tag(name = "后台管理-质素系数配置")
@RequiredArgsConstructor
public class DriverQualityCoefficientConfigController {

    private final DriverQualityCoefficientConfigService driverQualityCoefficientConfigService;

    @GetMapping("/list")
    @Operation(summary = "获取质素系数配置列表")
    @TokenRequired
    @RequirePermission("quality:coefficient:list")
    public ApiResult<List<DriverQualityCoefficientConfig>> list() {
        try {
            List<DriverQualityCoefficientConfig> result = driverQualityCoefficientConfigService.getAllActive();
            return ApiResult.success(result);
        } catch (Exception e) {
            log.error("获取质素系数配置列表失败", e);
            return ApiResult.fail("获取列表失败");
        }
    }
}