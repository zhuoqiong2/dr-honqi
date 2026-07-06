package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.service.dto.QualityScoreBatchDTO;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.service.entity.DriverQualityScoreConfig;
import com.dr.driver.service.service.AdminQualityScoreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 质素评分配置管理 Controller
 */
@Slf4j
@RestController
@RequestMapping("/quality-score")
@Tag(name = "后台管理-质素评分配置")
@RequiredArgsConstructor
public class QualityScoreConfigController {

    private final AdminQualityScoreService adminQualityScoreService;


    @GetMapping("/listTree")
    @Operation(summary = "获取质素评分配置树形结构列表")
    @TokenRequired
    @RequirePermission("quality-score:config:tree")
    public ApiResult<List<DriverQualityScoreConfig>> listTree() {
        try {
            List<DriverQualityScoreConfig> result = adminQualityScoreService.adminListTree();
            return ApiResult.success(result);
        } catch (Exception e) {
            log.error("获取质素评分配置树形结构失败", e);
            return ApiResult.fail("获取树形结构失败");
        }
    }

    @PostMapping("/batchAdd")
    @Operation(summary = "批量新增质素评分配置")
    @TokenRequired
    public ApiResult<?> batchAdd(@Validated @RequestBody QualityScoreBatchDTO batchDTO) {
        try {
            boolean result = adminQualityScoreService.adminBatchAdd(batchDTO);
            return result ? ApiResult.success() : ApiResult.fail("批量新增失败");
        } catch (Exception e) {
            log.error("批量新增质素评分配置失败", e);
            return ApiResult.fail("批量新增失败");
        }
    }

    @PutMapping("/batchUpdate")
    @Operation(summary = "批量更新质素评分配置")
    @TokenRequired
    public ApiResult<?> batchUpdate(@Validated @RequestBody QualityScoreBatchDTO batchDTO) {
        try {
            boolean result = adminQualityScoreService.adminBatchUpdate(batchDTO);
            return result ? ApiResult.success() : ApiResult.fail("批量更新失败");
        } catch (Exception e) {
            log.error("批量更新质素评分配置失败", e);
            return ApiResult.fail("批量更新失败");
        }
    }

    @DeleteMapping("/batchDelete")
    @Operation(summary = "批量删除质素评分配置")
    @TokenRequired
    public ApiResult<?> batchDelete(@RequestBody Map<String, List<Integer>> deleteDTO) {
        try {
            List<Integer> dimensionIds = deleteDTO.get("dimensionIds");
            boolean result = adminQualityScoreService.adminBatchDelete(dimensionIds);
            return result ? ApiResult.success() : ApiResult.fail("批量删除失败");
        } catch (Exception e) {
            log.error("批量删除质素评分配置失败", e);
            return ApiResult.fail("批量删除失败");
        }
    }

    @PostMapping("/add")
    @Operation(summary = "新增评分维度配置")
    @TokenRequired
    public ApiResult<?> addDimension(@Validated @RequestBody DriverQualityScoreConfig config) {
        boolean result = adminQualityScoreService.adminAddDimension(config);
        return result ? ApiResult.success() : ApiResult.fail("新增失败");
    }

    @PutMapping("/update")
    @Operation(summary = "更新评分维度配置")
    @TokenRequired
    public ApiResult<?> updateDimension(@Validated @RequestBody DriverQualityScoreConfig config) {
        boolean result = adminQualityScoreService.adminUpdateDimension(config);
        return result ? ApiResult.success() : ApiResult.fail("更新失败");
    }

    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除评分维度配置")
    @TokenRequired
    public ApiResult<?> deleteDimension(@PathVariable Integer id) {
        boolean result = adminQualityScoreService.adminDeleteDimension(id);
        return result ? ApiResult.success() : ApiResult.fail("删除失败");
    }
}