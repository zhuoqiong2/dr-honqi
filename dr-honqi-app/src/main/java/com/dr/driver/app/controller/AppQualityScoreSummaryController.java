package com.dr.driver.app.controller;


import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.service.dto.DriverQualityScoreSummaryDTO;
import com.dr.driver.service.entity.DriverQualityScoreMonthly;
import com.dr.driver.service.entity.DriverQualityScoreSummary;
import com.dr.driver.service.service.DriverQualityScoreMonthlyService;
import com.dr.driver.service.service.DriverQualityScoreSummaryService;
import com.dr.driver.service.service.OrderService;
import com.dr.driver.service.service.VehicleChargeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/**
 * 素质评分综合表 App 端控制器
 */
@Slf4j
@RestController
@RequestMapping("/quality-score-summary")
@Tag(name = "素质评分综合")
@RequiredArgsConstructor
public class AppQualityScoreSummaryController {

    private final DriverQualityScoreSummaryService qualityScoreSummaryService;
    private final OrderService orderService;
    private final VehicleChargeService vehicleChargeService;
    private final DriverQualityScoreMonthlyService driverQualityScoreMonthlyService;


    @GetMapping("/history")
    @Operation(summary = "获取历史素质评分综合")
    public AppResult<DriverQualityScoreSummaryDTO> getHistorySummary(
            @Parameter(description = "日期，格式YYYY-MM-DD") @RequestParam String date) {
        try {
            Long driverId = AppUserContext.getCurrentUserId();
            if (driverId == null) {
                return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
            }
            // 直接从订单计算实时数据
            DriverQualityScoreSummaryDTO dto = calculateFromOrders(driverId, date);
            return AppResult.success(dto);
        } catch (Exception e) {
            log.error("获取历史素质评分综合失败: {}", e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }


    @GetMapping("/getScoreMonthlyList")
    @Operation(summary = "获取月结素质评分")
    public AppResult<DriverQualityScoreMonthly> getScoreMonthly(
            @Parameter(description = "日期，格式YYYYMM") @RequestParam String monthlyDate) {
        try {
            Long driverId = AppUserContext.getCurrentUserId();
            if (driverId == null) {
                return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
            }
            return AppResult.success(driverQualityScoreMonthlyService.getScoreMonthlyList(driverId, monthlyDate));
        } catch (Exception e) {
            log.error("获取历史素质评分综合失败: {}", e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 直接从订单表和充电记录表计算当日数据
     */
    private DriverQualityScoreSummaryDTO calculateFromOrders(Long driverId, String dateStr) {
        DriverQualityScoreSummaryDTO dto = new DriverQualityScoreSummaryDTO();
        dto.setDriverId(driverId);
        dto.setCalculateDate(dateStr);

        LocalDate date = LocalDate.parse(dateStr);
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.atTime(LocalTime.MAX);

        // 从订单表查询当日数据
        Map<String, Object> orderStats = orderService.getDailyStatsByDriverId(driverId, dayStart, dayEnd);
        if (orderStats != null) {
            // 出勤班数 = 订单数量
            dto.setAttendanceShifts(((Number) orderStats.getOrDefault("orderCount", 0)).intValue());
            // 当日里程
            Object mileageObj = orderStats.get("totalMileage");
            dto.setTotalMileage(mileageObj != null ? new BigDecimal(mileageObj.toString()) : BigDecimal.ZERO);
            // 当日POS交易额
            Object posAmountObj = orderStats.get("totalPosAmount");
            dto.setTotalPosAmount(posAmountObj != null ? new BigDecimal(posAmountObj.toString()) : BigDecimal.ZERO);
            // 当日现金金额
            Object cashAmountObj = orderStats.get("totalCashAmount");
            dto.setTotalCashAmount(cashAmountObj != null ? new BigDecimal(cashAmountObj.toString()) : BigDecimal.ZERO);
        } else {
            dto.setAttendanceShifts(0);
            dto.setTotalMileage(BigDecimal.ZERO);
            dto.setTotalPosAmount(BigDecimal.ZERO);
            dto.setTotalCashAmount(BigDecimal.ZERO);
        }

        // 从充电记录表查询当日充换电数据
        Map<String, Object> chargeStats = vehicleChargeService.getDailyChargeStatsByDriverId(driverId, dayStart, dayEnd);
        if (chargeStats != null) {
            // 换电次数 (type=2)
            dto.setPowerSwapCount(((Number) chargeStats.getOrDefault("powerSwapCount", 0)).intValue());
            // 充电次数 (type=1)
            dto.setChargingCount(((Number) chargeStats.getOrDefault("chargingCount", 0)).intValue());
        } else {
            dto.setPowerSwapCount(0);
            dto.setChargingCount(0);
        }

        // 从评分汇总表获取评分数据（如果没有则返回默认值）
        DriverQualityScoreSummary summary = qualityScoreSummaryService.getByDriverIdAndDate(driverId, dateStr);
        if (summary != null) {
            dto.setId(summary.getId());
            dto.setDriverName(summary.getDriverName());
            dto.setDriverPhone(summary.getDriverPhone());
            dto.setScoreMonth(summary.getScoreMonth());
            dto.setSafeDrivingScore(summary.getSafeDrivingScore());
            dto.setCarEnvironmentScore(summary.getCarEnvironmentScore());
            dto.setPowerStationScore(summary.getPowerStationScore());
            dto.setAttendanceActivityScore(summary.getAttendanceActivityScore());
            dto.setTotalQualityScore(summary.getTotalQualityScore());
            dto.setQualityCoefficient(summary.getQualityCoefficient());
//            dto.setRankInCompany(summary.getRankInCompany());
//            dto.setRankPercentage(summary.getRankPercentage());
            dto.setScoreTrend(summary.getScoreTrend());
            dto.setLastDayScore(summary.getLastDayScore());
        }

        return dto;
    }

}
