package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.admin.dto.DashboardDataDTO;
import com.dr.driver.admin.dto.DashboardDataDTO.*;
import com.dr.driver.service.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * 数据看板控制器
 */
@RestController
@RequestMapping("/dashboard")
@Tag(name = "数据看板")
@RequiredArgsConstructor
public class DashboardController {

    private final DriverRwbSummaryService driverRwbSummaryService;
    private final DriverUserService driverUserService;
    private final OrderService orderService;
    private final VehicleChargeService vehicleChargeService;

    @GetMapping("/data")
    @Operation(summary = "获取数据看板")
    public ApiResult<DashboardDataDTO> getDashboardData() {
        DashboardDataDTO dto = new DashboardDataDTO();

        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);
        LocalDate dayBeforeYesterday = today.minusDays(2);
        LocalDate firstDayOfMonth = today.withDayOfMonth(1);
        LocalDate firstDayOfLastMonth = firstDayOfMonth.minusMonths(1);
        LocalDate lastDayOfLastMonth = firstDayOfMonth.minusDays(1);

        String todayStr = today.format(DateTimeFormatter.ISO_LOCAL_DATE);
        String yesterdayStr = yesterday.format(DateTimeFormatter.ISO_LOCAL_DATE);
        String dayBeforeYesterdayStr = dayBeforeYesterday.format(DateTimeFormatter.ISO_LOCAL_DATE);
        String firstDayOfMonthStr = firstDayOfMonth.format(DateTimeFormatter.ISO_LOCAL_DATE);
        String firstDayOfLastMonthStr = firstDayOfLastMonth.format(DateTimeFormatter.ISO_LOCAL_DATE);
        String lastDayOfLastMonthStr = lastDayOfLastMonth.format(DateTimeFormatter.ISO_LOCAL_DATE);

        // 1. RWB数据
        DashboardDataDTO.RwbData rwbData = new DashboardDataDTO.RwbData();
        // 今日
        Map<String, Object> todayRwb = driverRwbSummaryService.getRwbStatsByDateRange(todayStr, todayStr);
        if (todayRwb != null) {
            rwbData.setRwbOutputToday(toBigDecimal(todayRwb.get("totalOutput")));
            rwbData.setMileageMiningToday(toInt(todayRwb.get("mileageMining")));
            rwbData.setPosMiningToday(toInt(todayRwb.get("posMining")));
            rwbData.setBatterySwapRewardToday(toInt(todayRwb.get("batterySwapReward")));
            rwbData.setAchievementRewardToday(toInt(todayRwb.get("achievementReward")));
        }
        // 昨日
        Map<String, Object> yesterdayRwb = driverRwbSummaryService.getRwbStatsByDateRange(yesterdayStr, yesterdayStr);
        if (yesterdayRwb != null) {
            rwbData.setRwbOutputYesterday(toBigDecimal(yesterdayRwb.get("totalOutput")));
            rwbData.setMileageMiningYesterday(toInt(yesterdayRwb.get("mileageMining")));
            rwbData.setPosMiningYesterday(toInt(yesterdayRwb.get("posMining")));
            rwbData.setBatterySwapRewardYesterday(toInt(yesterdayRwb.get("batterySwapReward")));
            rwbData.setAchievementRewardYesterday(toInt(yesterdayRwb.get("achievementReward")));
        }
        // 前天
        Map<String, Object> dayBeforeYesterdayRwb = driverRwbSummaryService.getRwbStatsByDateRange(dayBeforeYesterdayStr, dayBeforeYesterdayStr);
        if (dayBeforeYesterdayRwb != null) {
            rwbData.setRwbOutputDayBeforeYesterday(toBigDecimal(dayBeforeYesterdayRwb.get("totalOutput")));
            rwbData.setMileageMiningDayBeforeYesterday(toInt(dayBeforeYesterdayRwb.get("mileageMining")));
            rwbData.setPosMiningDayBeforeYesterday(toInt(dayBeforeYesterdayRwb.get("posMining")));
            rwbData.setBatterySwapRewardDayBeforeYesterday(toInt(dayBeforeYesterdayRwb.get("batterySwapReward")));
            rwbData.setAchievementRewardDayBeforeYesterday(toInt(dayBeforeYesterdayRwb.get("achievementReward")));
        }
        // 本月
        Map<String, Object> thisMonthRwb = driverRwbSummaryService.getRwbStatsByDateRange(firstDayOfMonthStr, todayStr);
        if (thisMonthRwb != null) {
            rwbData.setRwbOutputThisMonth(toBigDecimal(thisMonthRwb.get("totalOutput")));
            rwbData.setMileageMiningThisMonth(toInt(thisMonthRwb.get("mileageMining")));
            rwbData.setPosMiningThisMonth(toInt(thisMonthRwb.get("posMining")));
            rwbData.setBatterySwapRewardThisMonth(toInt(thisMonthRwb.get("batterySwapReward")));
            rwbData.setAchievementRewardThisMonth(toInt(thisMonthRwb.get("achievementReward")));
        }
        // 上月
        Map<String, Object> lastMonthRwb = driverRwbSummaryService.getRwbStatsByDateRange(firstDayOfLastMonthStr, lastDayOfLastMonthStr);
        if (lastMonthRwb != null) {
            rwbData.setRwbOutputLastMonth(toBigDecimal(lastMonthRwb.get("totalOutput")));
            rwbData.setMileageMiningLastMonth(toInt(lastMonthRwb.get("mileageMining")));
            rwbData.setPosMiningLastMonth(toInt(lastMonthRwb.get("posMining")));
            rwbData.setBatterySwapRewardLastMonth(toInt(lastMonthRwb.get("batterySwapReward")));
            rwbData.setAchievementRewardLastMonth(toInt(lastMonthRwb.get("achievementReward")));
        }
        // 总计
        Map<String, Object> totalRwb = driverRwbSummaryService.getRwbStatsTotal();
        if (totalRwb != null) {
            rwbData.setRwbOutputTotal(toBigDecimal(totalRwb.get("totalOutput")));
            rwbData.setMileageMiningTotal(toInt(totalRwb.get("mileageMining")));
            rwbData.setPosMiningTotal(toInt(totalRwb.get("posMining")));
            rwbData.setBatterySwapRewardTotal(toInt(totalRwb.get("batterySwapReward")));
            rwbData.setAchievementRewardTotal(toInt(totalRwb.get("achievementReward")));
        }
        dto.setRwbData(rwbData);

        // 2. 司机数据
        DashboardDataDTO.DriverData driverData = new DashboardDataDTO.DriverData();
        // 总司机数
        driverData.setTotalDrivers(driverUserService.count());
        // 今日活跃司机
        Long activeToday = orderService.getActiveDriverCountByDateRange(todayStr, todayStr);
        driverData.setActiveDriversToday(activeToday != null ? activeToday : 0L);
        // 昨日活跃司机
        Long activeYesterday = orderService.getActiveDriverCountByDateRange(yesterdayStr, yesterdayStr);
        driverData.setActiveDriversYesterday(activeYesterday != null ? activeYesterday : 0L);
        // 前天活跃司机
        Long activeDayBeforeYesterday = orderService.getActiveDriverCountByDateRange(dayBeforeYesterdayStr, dayBeforeYesterdayStr);
        driverData.setActiveDriversDayBeforeYesterday(activeDayBeforeYesterday != null ? activeDayBeforeYesterday : 0L);
        // 本月活跃司机
        Long activeThisMonth = orderService.getActiveDriverCountByDateRange(firstDayOfMonthStr, todayStr);
        driverData.setActiveDriversThisMonth(activeThisMonth != null ? activeThisMonth : 0L);
        // 新增司机（一次SQL查询今日、昨日、前天、本月）
        LocalDateTime todayStart = LocalDateTime.of(today, LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(today, LocalTime.MAX);
        LocalDateTime yesterdayStart = LocalDateTime.of(yesterday, LocalTime.MIN);
        LocalDateTime yesterdayEnd = LocalDateTime.of(yesterday, LocalTime.MAX);
        LocalDateTime dayBeforeYesterdayStart = LocalDateTime.of(dayBeforeYesterday, LocalTime.MIN);
        LocalDateTime dayBeforeYesterdayEnd = LocalDateTime.of(dayBeforeYesterday, LocalTime.MAX);
        LocalDateTime firstDayOfMonthStart = LocalDateTime.of(firstDayOfMonth, LocalTime.MIN);
        LocalDateTime firstDayOfMonthEnd = LocalDateTime.of(today, LocalTime.MAX);

        Map<String, Long> newDriverStats = driverUserService.countNewDriversByDateRanges(
                todayStart, todayEnd,
                yesterdayStart, yesterdayEnd,
                dayBeforeYesterdayStart, dayBeforeYesterdayEnd,
                firstDayOfMonthStart, firstDayOfMonthEnd
        );
        // 转换Map: date_type -> count
        Map<String, Long> statsMap = new java.util.HashMap<>();
        if (newDriverStats != null) {
            for (Map.Entry<String, Long> entry : newDriverStats.entrySet()) {
                statsMap.put(entry.getKey(), entry.getValue() != null ? entry.getValue() : 0L);
            }
        }
        driverData.setNewDriversToday(statsMap.getOrDefault("today", 0L));
        driverData.setNewDriversYesterday(statsMap.getOrDefault("yesterday", 0L));
        driverData.setNewDriversDayBeforeYesterday(statsMap.getOrDefault("dayBeforeYesterday", 0L));
        driverData.setNewDriversThisMonth(statsMap.getOrDefault("thisMonth", 0L));
        dto.setDriverData(driverData);

        // 3. 订单数据
        DashboardDataDTO.OrderData orderData = new DashboardDataDTO.OrderData();
        // 今日
        Map<String, Object> todayOrder = orderService.getOrderStatsByDateRange(todayStr, todayStr);
        if (todayOrder != null) {
            orderData.setOrderCountToday(toLong(todayOrder.get("orderCount")));
            orderData.setTotalMileageToday(toBigDecimal(todayOrder.get("totalMileage")));
            orderData.setPosRevenueToday(toBigDecimal(todayOrder.get("posRevenue")));
        } else {
            orderData.setOrderCountToday(0L);
            orderData.setTotalMileageToday(BigDecimal.ZERO);
            orderData.setPosRevenueToday(BigDecimal.ZERO);
        }
        // 昨日
        Map<String, Object> yesterdayOrder = orderService.getOrderStatsByDateRange(yesterdayStr, yesterdayStr);
        if (yesterdayOrder != null) {
            orderData.setOrderCountYesterday(toLong(yesterdayOrder.get("orderCount")));
            orderData.setTotalMileageYesterday(toBigDecimal(yesterdayOrder.get("totalMileage")));
            orderData.setPosRevenueYesterday(toBigDecimal(yesterdayOrder.get("posRevenue")));
        } else {
            orderData.setOrderCountYesterday(0L);
            orderData.setTotalMileageYesterday(BigDecimal.ZERO);
            orderData.setPosRevenueYesterday(BigDecimal.ZERO);
        }
        // 前天
        Map<String, Object> dayBeforeYesterdayOrder = orderService.getOrderStatsByDateRange(dayBeforeYesterdayStr, dayBeforeYesterdayStr);
        if (dayBeforeYesterdayOrder != null) {
            orderData.setOrderCountDayBeforeYesterday(toLong(dayBeforeYesterdayOrder.get("orderCount")));
            orderData.setTotalMileageDayBeforeYesterday(toBigDecimal(dayBeforeYesterdayOrder.get("totalMileage")));
            orderData.setPosRevenueDayBeforeYesterday(toBigDecimal(dayBeforeYesterdayOrder.get("posRevenue")));
        } else {
            orderData.setOrderCountDayBeforeYesterday(0L);
            orderData.setTotalMileageDayBeforeYesterday(BigDecimal.ZERO);
            orderData.setPosRevenueDayBeforeYesterday(BigDecimal.ZERO);
        }
        // 本月
        Map<String, Object> thisMonthOrder = orderService.getOrderStatsByDateRange(firstDayOfMonthStr, todayStr);
        if (thisMonthOrder != null) {
            orderData.setOrderCountThisMonth(toLong(thisMonthOrder.get("orderCount")));
            orderData.setTotalMileageThisMonth(toBigDecimal(thisMonthOrder.get("totalMileage")));
            orderData.setPosRevenueThisMonth(toBigDecimal(thisMonthOrder.get("posRevenue")));
        } else {
            orderData.setOrderCountThisMonth(0L);
            orderData.setTotalMileageThisMonth(BigDecimal.ZERO);
            orderData.setPosRevenueThisMonth(BigDecimal.ZERO);
        }
        // 上月
        Map<String, Object> lastMonthOrder = orderService.getOrderStatsByDateRange(firstDayOfLastMonthStr, lastDayOfLastMonthStr);
        if (lastMonthOrder != null) {
            orderData.setOrderCountLastMonth(toLong(lastMonthOrder.get("orderCount")));
            orderData.setTotalMileageLastMonth(toBigDecimal(lastMonthOrder.get("totalMileage")));
            orderData.setPosRevenueLastMonth(toBigDecimal(lastMonthOrder.get("posRevenue")));
        } else {
            orderData.setOrderCountLastMonth(0L);
            orderData.setTotalMileageLastMonth(BigDecimal.ZERO);
            orderData.setPosRevenueLastMonth(BigDecimal.ZERO);
        }
        // 总计
        Map<String, Object> totalOrder = orderService.getOrderStatsTotal();
        if (totalOrder != null) {
            orderData.setOrderCountTotal(toLong(totalOrder.get("orderCount")));
            orderData.setTotalMileageTotal(toBigDecimal(totalOrder.get("totalMileage")));
            orderData.setPosRevenueTotal(toBigDecimal(totalOrder.get("posRevenue")));
        } else {
            orderData.setOrderCountTotal(0L);
            orderData.setTotalMileageTotal(BigDecimal.ZERO);
            orderData.setPosRevenueTotal(BigDecimal.ZERO);
        }
        dto.setOrderData(orderData);

        // 4. 充电换电数据
        DashboardDataDTO.ChargingData chargingData = new DashboardDataDTO.ChargingData();
        // 今日
        Map<String, Object> todayCharge = vehicleChargeService.getChargingStatsByDateRange(todayStr, todayStr);
        if (todayCharge != null) {
            chargingData.setSwapCountToday(toInt(todayCharge.get("swapCount")));
            chargingData.setChargeCountToday(toInt(todayCharge.get("chargeCount")));
        } else {
            chargingData.setSwapCountToday(0);
            chargingData.setChargeCountToday(0);
        }
        // 昨日
        Map<String, Object> yesterdayCharge = vehicleChargeService.getChargingStatsByDateRange(yesterdayStr, yesterdayStr);
        if (yesterdayCharge != null) {
            chargingData.setSwapCountYesterday(toInt(yesterdayCharge.get("swapCount")));
            chargingData.setChargeCountYesterday(toInt(yesterdayCharge.get("chargeCount")));
        } else {
            chargingData.setSwapCountYesterday(0);
            chargingData.setChargeCountYesterday(0);
        }
        // 前天
        Map<String, Object> dayBeforeYesterdayCharge = vehicleChargeService.getChargingStatsByDateRange(dayBeforeYesterdayStr, dayBeforeYesterdayStr);
        if (dayBeforeYesterdayCharge != null) {
            chargingData.setSwapCountDayBeforeYesterday(toInt(dayBeforeYesterdayCharge.get("swapCount")));
            chargingData.setChargeCountDayBeforeYesterday(toInt(dayBeforeYesterdayCharge.get("chargeCount")));
        } else {
            chargingData.setSwapCountDayBeforeYesterday(0);
            chargingData.setChargeCountDayBeforeYesterday(0);
        }
        // 本月
        Map<String, Object> thisMonthCharge = vehicleChargeService.getChargingStatsByDateRange(firstDayOfMonthStr, todayStr);
        if (thisMonthCharge != null) {
            chargingData.setSwapCountThisMonth(toInt(thisMonthCharge.get("swapCount")));
            chargingData.setChargeCountThisMonth(toInt(thisMonthCharge.get("chargeCount")));
        } else {
            chargingData.setSwapCountThisMonth(0);
            chargingData.setChargeCountThisMonth(0);
        }
        // 上月
        Map<String, Object> lastMonthCharge = vehicleChargeService.getChargingStatsByDateRange(firstDayOfLastMonthStr, lastDayOfLastMonthStr);
        if (lastMonthCharge != null) {
            chargingData.setSwapCountLastMonth(toInt(lastMonthCharge.get("swapCount")));
            chargingData.setChargeCountLastMonth(toInt(lastMonthCharge.get("chargeCount")));
        } else {
            chargingData.setSwapCountLastMonth(0);
            chargingData.setChargeCountLastMonth(0);
        }
        // 总计
        Map<String, Object> totalCharge = vehicleChargeService.getChargingStatsTotal();
        if (totalCharge != null) {
            chargingData.setSwapCountTotal(toInt(totalCharge.get("swapCount")));
            chargingData.setChargeCountTotal(toInt(totalCharge.get("chargeCount")));
        } else {
            chargingData.setSwapCountTotal(0);
            chargingData.setChargeCountTotal(0);
        }
        dto.setChargingData(chargingData);

        return ApiResult.success(dto);
    }

    private BigDecimal toBigDecimal(Object obj) {
        if (obj == null) {
            return BigDecimal.ZERO;
        }
        if (obj instanceof BigDecimal) {
            return (BigDecimal) obj;
        }
        if (obj instanceof Number) {
            return new BigDecimal(obj.toString());
        }
        return BigDecimal.ZERO;
    }

    private Integer toInt(Object obj) {
        if (obj == null) {
            return 0;
        }
        if (obj instanceof Number) {
            return ((Number) obj).intValue();
        }
        try {
            return Integer.parseInt(obj.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private Long toLong(Object obj) {
        if (obj == null) {
            return 0L;
        }
        if (obj instanceof Number) {
            return ((Number) obj).longValue();
        }
        try {
            return Long.parseLong(obj.toString());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
