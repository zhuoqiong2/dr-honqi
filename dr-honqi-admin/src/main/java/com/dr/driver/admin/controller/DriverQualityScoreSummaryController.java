package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.dto.QualityScoreSummaryPageParamDTO;
import com.dr.driver.service.dto.DriverQualityScoreSummaryDTO;
import com.dr.driver.service.entity.DriverQualityScoreSummary;
import com.dr.driver.service.service.DriverQualityScoreSummaryService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;


/**
 * 素质评分综合表管理控制器
 */
@Tag(name = "后台管理-质素评分日报")
@RestController
@RequestMapping("/quality-score-summary")
@RequiredArgsConstructor
public class DriverQualityScoreSummaryController {

    private final DriverQualityScoreSummaryService qualityScoreSummaryService;

    @PostMapping("/list")
    @Operation(summary = "查询素质评分综合列表")
    @TokenRequired
    @RequirePermission("quality:summary:list")
    public ApiResult<IPage<DriverQualityScoreSummaryDTO>> list(@Valid @RequestBody QualityScoreSummaryPageParamDTO pageDTO) {

        Page<DriverQualityScoreSummary> pageInfo = new Page<>(pageDTO.getPage(), pageDTO.getPageSize());
        IPage<DriverQualityScoreSummary> result = qualityScoreSummaryService.pageByDate(pageInfo, pageDTO.getDate(), pageDTO.getDriverName());

        // 转换为DTO
        IPage<DriverQualityScoreSummaryDTO> dtoPage = result.convert(DriverQualityScoreSummaryDTO::fromEntity);

        return ApiResult.success(dtoPage);
    }

    @GetMapping("/detail")
    @Operation(summary = "查询素质评分综合详情")
    @TokenRequired
    @RequirePermission("quality:summary:detail")
    public ApiResult<DriverQualityScoreSummaryDTO> detail(
            @RequestParam Long driverId,
            @RequestParam String date) {

        DriverQualityScoreSummary summary = qualityScoreSummaryService.getByDriverIdAndDate(driverId, date);
        if (summary == null) {
            return ApiResult.fail("未找到评分记录");
        }

        return ApiResult.success(DriverQualityScoreSummaryDTO.fromEntity(summary));
    }

    @GetMapping("/calculate")
    @Operation(summary = "计算素质评分综合(日)")
    @TokenRequired
    @RequirePermission("quality:summary:calculate")
    public ApiResult<Boolean> calculate(
            @RequestParam Long driverId,
            @RequestParam String date) {

        boolean result = qualityScoreSummaryService.calculateAndUpdateDailySummary(driverId, date);
        return result ? ApiResult.success(true) : ApiResult.fail("计算失败");
    }

}
