package com.dr.driver.admin.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.dto.DriverQualityScoreMonthlyDTO;
import com.dr.driver.common.common.dto.QualityScoreMonthlyPageParamDTO;
import com.dr.driver.service.service.DriverQualityScoreMonthlyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * 司机月度素质评分管理控制器
 */
@Tag(name = "后台管理-质素评分月报")
@RestController
@RequestMapping("/quality-score-monthly")
@RequiredArgsConstructor
public class DriverQualityScoreMonthlyController {

    private final DriverQualityScoreMonthlyService qualityScoreMonthlyService;

    @PostMapping("/list")
    @Operation(summary = "查询月度素质评分列表")
    @TokenRequired
    @RequirePermission("quality:monthly:list")
    public ApiResult<Page<DriverQualityScoreMonthlyDTO>> list(@Valid @RequestBody QualityScoreMonthlyPageParamDTO pageDTO) {

        Page<DriverQualityScoreMonthlyDTO> pageInfo = new Page<>(pageDTO.getPage(), pageDTO.getPageSize());

        // 连表查询
        Page<DriverQualityScoreMonthlyDTO> result = qualityScoreMonthlyService.selectPageWithDriver(
                pageInfo, pageDTO.getScoreMonth(), pageDTO.getDriverName());

        return ApiResult.success(result);
    }
}