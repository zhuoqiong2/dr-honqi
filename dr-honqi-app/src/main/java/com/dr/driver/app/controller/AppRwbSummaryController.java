package com.dr.driver.app.controller;

import cn.hutool.core.util.ObjectUtil;
import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.common.common.dto.DriverRwbSummaryDTO;
import com.dr.driver.service.entity.*;
import com.dr.driver.service.service.DriverRwbExchangeRecordService;
import com.dr.driver.service.service.DriverRwbSummaryService;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.DriverLevelConfigService;
import com.dr.driver.service.service.DriverQualityCoefficientConfigService;
import com.dr.driver.service.service.DriverQualityScoreSummaryService;
import com.dr.driver.service.service.DriverVehicleOrderService;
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
import java.time.format.DateTimeFormatter;

/**
 * RWB综合表 App 端控制器
 */
@Slf4j
@RestController
@RequestMapping("/rwb-summary")
@Tag(name = "RWB综合")
@RequiredArgsConstructor
public class AppRwbSummaryController {

    private final DriverRwbSummaryService rwbSummaryService;
    private final DriverRwbExchangeRecordService rwbExchangeRecordService;
    private final DriverVehicleOrderService driverVehicleOrderService;
    private final DriverUserService driverUserService;
    private final DriverLevelConfigService levelConfigService;
    private final DriverQualityScoreSummaryService qualityScoreSummaryService;
    private final DriverQualityCoefficientConfigService qualityCoefficientConfigService;

    @GetMapping("/yesterday")
    @Operation(summary = "获取昨日RWB综合")
    public AppResult<DriverRwbSummaryDTO> getYesterdaySummary() {
        try {
            Long driverId = AppUserContext.getCurrentUserId();
            if (driverId == null) {
                return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
            }
            // 获取昨日日期
            String yesterday = java.time.LocalDate.now().minusDays(1).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            DriverRwbSummary summary = rwbSummaryService.getByDriverIdAndDate(driverId, yesterday);
            if (summary == null) {
                return AppResult.success();
            }
            return AppResult.success(DriverRwbSummaryDTO.fromEntity(summary));
        } catch (Exception e) {
            log.error("获取昨日RWB综合失败: {}", e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    @GetMapping("/history")
    @Operation(summary = "获取历史RWB综合")
    public AppResult<DriverRwbSummaryDTO> getHistorySummary(
            @Parameter(description = "日期，格式YYYY-MM-DD") @RequestParam String date) {
        try {
            Long driverId = AppUserContext.getCurrentUserId();
            if (driverId == null) {
                return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
            }
            DriverRwbSummary summary = rwbSummaryService.getByDriverIdAndDate(driverId, date);
            DriverRwbSummaryDTO dto;
            if (ObjectUtil.isEmpty(summary)) {
                // 创建空DTO，所有数值字段默认为0
                dto = new DriverRwbSummaryDTO();
                dto.setMileageMiningRwb(0);
                dto.setPosMiningRwb(0);
                dto.setBatterySwapRewardRwb(0);
                dto.setAchievementRewardRwb(0);
                dto.setContinuousWorkBonusRwb(0);
                dto.setTotalOutputRwb(BigDecimal.ZERO);
                dto.setTotalIncomeRwb(BigDecimal.ZERO);
                dto.setQualityCoefficient(BigDecimal.ZERO);
                dto.setLastDayRwb(BigDecimal.ZERO);
                dto.setTodayUsedRwb(BigDecimal.ZERO);
                dto.setChargeCount(0);
                dto.setSwapCount(0);
                dto.setChargeAmount(BigDecimal.ZERO);
                dto.setSwapAmount(BigDecimal.ZERO);
                dto.setMileage(BigDecimal.ZERO);
                dto.setWorkCount(0);
                dto.setPosAmount(BigDecimal.ZERO);
                dto.setContinuousSafeMileage(BigDecimal.ZERO);
                dto.setTotalCashAmount(BigDecimal.ZERO);
                dto.setCalcStartTime(null);
                dto.setCalcEndTime(null);

                // 获取司机等级配置
                DriverUser driver = driverUserService.getById(driverId);
                if (driver != null && driver.getLevel() != null) {
                    DriverLevelConfig levelConfig = levelConfigService.getByLevel(driver.getLevel());
                    if (levelConfig != null && levelConfig.getLevelMultiplier() != null) {
                        dto.setLevelMultiplier(levelConfig.getLevelMultiplier());
                    } else {
                        dto.setLevelMultiplier(BigDecimal.ONE);
                    }
                } else {
                    dto.setLevelMultiplier(BigDecimal.ONE);
                }

                // 获取质素系数
                DriverQualityScoreSummary qualitySummary = qualityScoreSummaryService.getByDriverIdAndDate(driverId, date);
                if (qualitySummary != null && qualitySummary.getTotalQualityScore() != null) {
                    com.dr.driver.service.entity.DriverQualityCoefficientConfig config = qualityCoefficientConfigService.getByScore(qualitySummary.getTotalQualityScore());
                    if (config != null && config.getCoefficient() != null) {
                        dto.setQualityCoefficient(config.getCoefficient());
                    } else {
                        dto.setQualityCoefficient(BigDecimal.ONE);
                    }
                } else {
                    dto.setQualityCoefficient(BigDecimal.ONE);
                }
            } else {
                dto = DriverRwbSummaryDTO.fromEntity(summary);
            }

            // 昨日RWB改为取比入参日期早一天的数据的totalIncomeRwb
            LocalDate inputDate = LocalDate.parse(date);
            LocalDate yesterdayDate = inputDate.minusDays(1);
            String yesterdayStr = yesterdayDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            DriverRwbSummary yesterdaySummary = rwbSummaryService.getByDriverIdAndDate(driverId, yesterdayStr);
            if (yesterdaySummary != null && yesterdaySummary.getTotalIncomeRwb() != null) {
                dto.setLastDayRwb(yesterdaySummary.getTotalIncomeRwb());
            }

            BigDecimal totalCashAmount = driverVehicleOrderService.selectDailyPosAndCashSummary(driverId, date);
            dto.setTotalCashAmount(totalCashAmount);
            // 查询今日使用的RWB数量
            String today = LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            BigDecimal todayUsedRwb = rwbExchangeRecordService.getTodayUsedRwb(driverId, today);


            dto.setTodayUsedRwb(todayUsedRwb);

            return AppResult.success(dto);
        } catch (Exception e) {
            log.error("获取历史RWB综合失败: {}", e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

}
