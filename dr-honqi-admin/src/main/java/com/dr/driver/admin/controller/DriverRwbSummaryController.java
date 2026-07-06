package com.dr.driver.admin.controller;

import com.alibaba.excel.EasyExcel;
import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.admin.dto.RwbSummaryExportDTO;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.dto.DriverRwbSummaryDTO;
import com.dr.driver.common.common.dto.RwbSummaryPageParamDTO;
import com.dr.driver.service.entity.DriverRwbSummary;
import com.dr.driver.service.service.DriverRwbSummaryService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;

import java.math.BigDecimal;
import java.util.ArrayList;

import java.util.List;
import java.util.Map;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.net.URLEncoder;

/**
 * RWB综合表管理控制器
 */
@Tag(name = "RWB综合表管理")
@RestController
@RequestMapping("/rwb-summary")
@RequiredArgsConstructor
public class DriverRwbSummaryController {

    private final DriverRwbSummaryService rwbSummaryService;

    @PostMapping("/list")
    @Operation(summary = "查询RWB综合列表")
    @TokenRequired
    @RequirePermission("rwb:summary:list")
    public ApiResult<IPage<DriverRwbSummaryDTO>> list(@Valid @RequestBody RwbSummaryPageParamDTO pageDTO) {

        Page<DriverRwbSummary> pageInfo = new Page<>(pageDTO.getPage(), pageDTO.getPageSize());
        IPage<Map<String, Object>> result = rwbSummaryService.pageByDateWithQualityScore(pageInfo, pageDTO.getStartDate(), pageDTO.getEndDate(), pageDTO.getDriverName(), pageDTO.getExcludeUsernames());

        // 转换为DTO
        IPage<DriverRwbSummaryDTO> dtoPage = result.convert(DriverRwbSummaryDTO::fromMap);

        return ApiResult.success(dtoPage);
    }

    @GetMapping("/detail")
    @Operation(summary = "查询RWB综合详情")
    @TokenRequired
    @RequirePermission("rwb:summary:detail")
    public ApiResult<DriverRwbSummaryDTO> detail(
            @RequestParam Long driverId,
            @RequestParam String date) {

        DriverRwbSummary summary = rwbSummaryService.getByDriverIdAndDate(driverId, date);
        if (summary == null) {
            return ApiResult.fail("未找到RWB记录");
        }

        return ApiResult.success(DriverRwbSummaryDTO.fromEntity(summary));
    }

    @GetMapping("/calculate")
    @Operation(summary = "计算RWB综合(日)")
    @TokenRequired
    @RequirePermission("rwb:summary:calculate")
    public ApiResult<Boolean> calculate(
            @RequestParam Long driverId,
            @RequestParam String date) {

        boolean result = rwbSummaryService.calculateAndUpdateDailySummary(driverId, date);
        return result ? ApiResult.success(true) : ApiResult.fail("计算失败");
    }

    @PostMapping("/export")
    @Operation(summary = "导出司机个人素质评分与RWB产出每日综合数据")
    @TokenRequired
    @RequirePermission("rwb:summary:list")
    public void export(@Valid @RequestBody RwbSummaryPageParamDTO pageDTO, HttpServletResponse response) throws IOException {
        // 查询所有数据（关联素质评分）
        List<Map<String, Object>> list = rwbSummaryService.listByDateForExport(pageDTO.getStartDate(), pageDTO.getEndDate(), pageDTO.getDriverName(), pageDTO.getExcludeUsernames());

        // 转换为DTO列表
        List<RwbSummaryExportDTO> exportList = new ArrayList<>();
        for (Map<String, Object> map : list) {
            RwbSummaryExportDTO dto = new RwbSummaryExportDTO();
            dto.setCalculateDate(getString(map, "calculateDate"));
            dto.setDriverName(getString(map, "driverName"));
            dto.setDriverPhone(getString(map, "driverPhone"));
            dto.setMileageMiningRwb(getInteger(map, "mileageMiningRwb"));
            dto.setPosMiningRwb(getInteger(map, "posMiningRwb"));
            dto.setBatterySwapRewardRwb(getInteger(map, "batterySwapRewardRwb"));
            dto.setAchievementRewardRwb(getInteger(map, "achievementRewardRwb"));
            dto.setContinuousWorkBonusRwb(getInteger(map, "continuousWorkBonusRwb"));
            dto.setTotalOutputRwb(getBigDecimal(map, "totalOutputRwb"));
            dto.setTotalIncomeRwb(getBigDecimal(map, "totalIncomeRwb"));
            dto.setLevelMultiplier(getBigDecimal(map, "levelMultiplier"));
            dto.setQualityCoefficient(getBigDecimal(map, "qualityCoefficient"));
            dto.setLastDayRwb(getBigDecimal(map, "lastDayRwb"));
            dto.setChargeCount(getInteger(map, "chargeCount"));
            dto.setSwapCount(getInteger(map, "swapCount"));
            dto.setChargeAmount(getBigDecimal(map, "chargeAmount"));
            dto.setSwapAmount(getBigDecimal(map, "swapAmount"));
            dto.setSafeDrivingScore(getInteger(map, "safeDrivingScore"));
            dto.setCarEnvironmentScore(getInteger(map, "carEnvironmentScore"));
            dto.setPowerStationScore(getInteger(map, "powerStationScore"));
            dto.setAttendanceActivityScore(getInteger(map, "attendanceActivityScore"));
            dto.setTotalQualityScore(getBigDecimal(map, "totalQualityScore"));
            exportList.add(dto);
        }

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("司机个人素质评分与RWB产出每日综合数据", "UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

        // 直接导出
        EasyExcel.write(response.getOutputStream(), RwbSummaryExportDTO.class)
                .sheet("司机个人素质评分与RWB产出每日综合数据")
                .doWrite(exportList);
    }

    private Long getLong(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        return Long.parseLong(value.toString());
    }

    private Integer getInteger(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return Integer.parseInt(value.toString());
    }

    private BigDecimal getBigDecimal(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        if (value instanceof Number) {
            return new BigDecimal(value.toString());
        }
        return new BigDecimal(value.toString());
    }

    private String getString(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value == null ? null : value.toString();
    }

}
