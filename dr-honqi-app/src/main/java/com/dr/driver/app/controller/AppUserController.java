package com.dr.driver.app.controller;

import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.common.dto.request.app.UpdateEmailRequest;
import com.dr.driver.common.common.dto.request.app.UpdateNickNameRequest;
import com.dr.driver.common.common.dto.request.app.UpdateUserInfoRequest;
import com.dr.driver.common.common.dto.response.app.DriverMonthlyStatsResponse;
import com.dr.driver.common.common.dto.response.app.DriverTodayStatsResponse;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.service.entity.*;
import com.dr.driver.service.service.DriverFreeKwhCouponService;
import com.dr.driver.service.service.DriverLevelConfigService;
import com.dr.driver.service.service.DriverRwbExchangeRecordService;
import com.dr.driver.service.service.DriverRwbSummaryService;
import com.dr.driver.service.service.DriverQualityScoreSummaryService;
import com.dr.driver.service.service.DriverQualityScoreMonthlyService;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.OrderService;
import com.dr.driver.service.service.UploadService;
import com.dr.driver.service.service.VehicleChargeService;
import com.dr.driver.common.common.dto.response.ViewFileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/user")
@Tag(name = "用户管理")
@RequiredArgsConstructor
@Validated
public class AppUserController {

    private final DriverUserService driverUserService;
    private final OrderService orderService;
    private final UploadService uploadService;
    private final DriverLevelConfigService levelConfigService;
    private final DriverRwbExchangeRecordService rwbExchangeRecordService;
    private final DriverFreeKwhCouponService driverFreeKwhCouponService;
    private final DriverRwbSummaryService rwbSummaryService;
    private final DriverQualityScoreSummaryService qualityScoreSummaryService;
    private final DriverQualityScoreMonthlyService qualityScoreMonthlyService;
    private final VehicleChargeService vehicleChargeService;

    /**
     * 获取当前司机信息
     */
    @GetMapping("/driverInfo")
    @Operation(summary = "获取当前司机信息")
    public AppResult<Object> getCurrentDriverInfo() {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        DriverUser driverUser = driverUserService.getById(userId);
        if (driverUser == null) {
            log.error("用户不存在，userId: {}", userId);
            return AppResult.fail(ResultCodeEnum.USER_NOT_FOUND);
        }

        // 获取用户在租用中的车辆订单（包含车辆信息）
        List<Map<String, Object>> rentingOrdersWithVehicleInfo = orderService.getRentingOrdersWithVehicleInfoByDriverId(userId);

        // 处理头像URL，获取可访问的临时链接
        String avatarUrl = null;
        if (driverUser.getAvatar() != null && !driverUser.getAvatar().trim().isEmpty()) {
            try {
                ViewFileResponse viewResp = uploadService.viewFile(driverUser.getAvatar());
                if (viewResp != null && "0".equals(viewResp.getResult()) && viewResp.getUrl() != null) {
                    avatarUrl = viewResp.getUrl();
                }
            } catch (Exception e) {
                log.warn("获取头像链接失败: {}", e.getMessage());
            }
        }

        driverUser.setAvatar(avatarUrl);

        // 获取当前月份
        String currentMonth = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMM"));

        // 获取当月已使用的RWB数量
        BigDecimal monthlyUsedRwb = rwbExchangeRecordService.getMonthlyUsedRwb(userId, currentMonth);
        if (monthlyUsedRwb == null) {
            monthlyUsedRwb = BigDecimal.ZERO;
        }

        // 获取当前等级的RWB兑换上限
        Integer currentLevel = driverUser.getLevel();
        Integer monthlyExchangeLimit = 0;
        if (currentLevel != null) {
            DriverLevelConfig levelConfig = levelConfigService.getByLevel(currentLevel);
            if (levelConfig != null && levelConfig.getMonthlyExchangeLimit() != null) {
                monthlyExchangeLimit = levelConfig.getMonthlyExchangeLimit();
            }
        }

        // 获取优惠券统计数据
        Integer todayAvailableCouponCount = driverFreeKwhCouponService.getTodayAvailableCouponCount(userId);
        Integer monthlyUsedCouponCount = driverFreeKwhCouponService.getMonthlyUsedCouponCount(userId);
        Integer monthlyTotalCouponCount = driverFreeKwhCouponService.getMonthlyTotalCouponCount(userId);
        Integer expiredCouponCount = driverFreeKwhCouponService.getExpiredCouponCount(userId);

        // 获取昨日RWB日报数据
        LocalDate yesterday = LocalDate.now().minusDays(1);
        String yesterdayStr = yesterday.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        DriverRwbSummary dailyRwbSummary = rwbSummaryService.getByDriverIdAndDate(userId, yesterdayStr);
        // 昨日RWB产出
        BigDecimal yesterdayRwbOutput = dailyRwbSummary != null && dailyRwbSummary.getTotalIncomeRwb() != null
                ? dailyRwbSummary.getTotalIncomeRwb() : BigDecimal.ZERO;
        // 昨日RWB排名
//        Integer yesterdayRwbRank = dailyRwbSummary != null && dailyRwbSummary.getRankInCompany() != null
//                ? dailyRwbSummary.getRankInCompany() : null;

        // 获取昨日素质评分日报数据
        DriverQualityScoreSummary dailyQualitySummary = qualityScoreSummaryService.getByDriverIdAndDate(userId, yesterdayStr);
        // 昨日质素评分
        BigDecimal yesterdayQualityScore = dailyQualitySummary != null && dailyQualitySummary.getTotalQualityScore() != null
                ? dailyQualitySummary.getTotalQualityScore() : BigDecimal.ZERO;
        // 昨日质素评分排名
//        Integer yesterdayQualityRank = dailyQualitySummary != null && dailyQualitySummary.getRankInCompany() != null
//                ? dailyQualitySummary.getRankInCompany() : null;
        // 昨日质素系数
        BigDecimal yesterdayQualityCoefficient = dailyQualitySummary != null && dailyQualitySummary.getQualityCoefficient() != null
                ? dailyQualitySummary.getQualityCoefficient() : BigDecimal.ONE;

        // 构建响应数据
        Map<String, Object> responseData = new HashMap<>();
        // 司机基本信息
        responseData.put("driverInfo", driverUser);
        // 租用中的车辆订单列表
        responseData.put("rentingOrders", rentingOrdersWithVehicleInfo);
        // 本月已使用RWB数量（RWB兑换电量消耗的RWB）
        responseData.put("monthlyUsedRwb", monthlyUsedRwb);
        // 当前等级每月可兑换RWB上限
        responseData.put("monthlyExchangeLimit", monthlyExchangeLimit);
        // 今日可用换电优惠券数量（status=0且未过期）
        responseData.put("todayAvailableCouponCount", todayAvailableCouponCount);
        // 本月已使用优惠券数量（status=1）
        responseData.put("monthlyUsedCouponCount", monthlyUsedCouponCount);
        // 本月累计优惠券数量（本月创建的所有优惠券）
        responseData.put("monthlyTotalCouponCount", monthlyTotalCouponCount);
        // 已过期优惠券数量（status=0且已过期的，根据过期时间判断）
        responseData.put("expiredCouponCount", expiredCouponCount);
        // 昨日RWB产出
        responseData.put("yesterdayRwbOutput", yesterdayRwbOutput);
        // 昨日RWB排名
//        responseData.put("yesterdayRwbRank", yesterdayRwbRank);
        // 昨日质素评分
        responseData.put("yesterdayQualityScore", yesterdayQualityScore);
        // 昨日质素评分排名
//        responseData.put("yesterdayQualityRank", yesterdayQualityRank);
        // 昨日质素系数
        responseData.put("yesterdayQualityCoefficient", yesterdayQualityCoefficient);

        // 今日使用RWB数量
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        BigDecimal todayUsedRwb = rwbExchangeRecordService.getTodayUsedRwb(userId, today);
        if (todayUsedRwb == null) {
            todayUsedRwb = BigDecimal.ZERO;
        }
        responseData.put("todayUsedRwb", todayUsedRwb);

        // 等级倍率从配置表获取
        BigDecimal levelMultiplier = BigDecimal.ONE;
        if (currentLevel != null && currentLevel > 0) {
            DriverLevelConfig levelConfig = levelConfigService.getByLevel(currentLevel);
            if (levelConfig != null && levelConfig.getLevelMultiplier() != null) {
                levelMultiplier = levelConfig.getLevelMultiplier();
            }
        }
        responseData.put("levelMultiplier", levelMultiplier);

        return AppResult.success(responseData);
    }

    /**
     * 获取当前司机车辆状态
     */
    @GetMapping("/carStatus")
    @Operation(summary = "获取当前司机车辆状态")
    public AppResult<Map<String, Integer>> getCurrentDriverCarStatus() {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        DriverUser driverUser = driverUserService.getById(userId);
        if (driverUser == null) {
            log.error("用户不存在，userId: {}", userId);
            return AppResult.fail(ResultCodeEnum.USER_NOT_FOUND);
        }

        // 构建响应数据，只返回car_status
        Map<String, Integer> responseData = new HashMap<>();
        responseData.put("carStatus", driverUser.getCarStatus());

        return AppResult.success(responseData);
    }

    /**
     * 修改当前司机昵称
     */
    @PostMapping("/updateNickName")
    @Operation(summary = "修改昵称")
    public AppResult<Void> updateNickName(@RequestBody @Validated UpdateNickNameRequest request) {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        DriverUser driverUser = driverUserService.getById(userId);
        if (driverUser == null) {
            log.error("用户不存在，userId: {}", userId);
            return AppResult.fail(ResultCodeEnum.USER_NOT_FOUND);
        }

        // 更新昵称
        driverUser.setNickName(request.getNickName());
        driverUserService.updateById(driverUser);

        log.info("用户 {} 修改昵称为: {}", userId, request.getNickName());
        return AppResult.success();
    }

    /**
     * 绑定邮箱
     */
    @PostMapping("/bindEmail")
    @Operation(summary = "绑定邮箱")
    public AppResult<Void> bindEmail(@RequestBody @Validated UpdateEmailRequest request) {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        DriverUser driverUser = driverUserService.getById(userId);
        if (driverUser == null) {
            log.error("用户不存在，userId: {}", userId);
            return AppResult.fail(ResultCodeEnum.USER_NOT_FOUND);
        }

        // 更新邮箱
        driverUser.setEmail(request.getEmail());
        driverUserService.updateById(driverUser);

        log.info("用户 {} 绑定邮箱: {}", userId, request.getEmail());
        return AppResult.success();
    }

    /**
     * 修改当前司机用户信息（昵称+头像）
     */
    @PostMapping("/updateUserInfo")
    @Operation(summary = "修改用户信息（昵称+头像）")
    public AppResult<Map<String, String>> updateUserInfo(@RequestBody @Validated UpdateUserInfoRequest request) {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        log.error("当前修改的用户为:{}, 昵称为:{}, 头像为:{}", userId, request.getNickName(), request.getAvatar());
        DriverUser driverUser = driverUserService.getById(userId);
        if (driverUser == null) {
            log.error("用户不存在，userId: {}", userId);
            return AppResult.fail(ResultCodeEnum.USER_NOT_FOUND);
        }

        // 处理昵称修改
        if (request.getNickName() != null && !request.getNickName().trim().isEmpty()) {
            driverUser.setNickName(request.getNickName().trim());
        }

        // 处理头像URL
        if (request.getAvatar() != null && !request.getAvatar().trim().isEmpty()) {
            driverUser.setAvatar(request.getAvatar().trim());
        }

        driverUserService.updateById(driverUser);

        Map<String, String> result = new HashMap<>();
        if (request.getNickName() != null && !request.getNickName().trim().isEmpty()) {
            result.put("nickName", request.getNickName().trim());
        }
        if (request.getAvatar() != null && !request.getAvatar().trim().isEmpty()) {
            result.put("avatarUrl", request.getAvatar().trim());
        }

        log.info("用户 {} 修改用户信息成功", userId);
        return AppResult.success(result);
    }

    /**
     * 获取用户累计统计数据
     * 总累计里程数，总累计pos余额，总素质评分，连续出勤天数，累计换电次数，累计充电次数
     * 数据直接从订单表汇总获取
     */
    @GetMapping("/cumulativeStats")
    @Operation(summary = "获取用户累计统计数据")
    public AppResult<Map<String, Object>> getCumulativeStats() {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        // 从订单表汇总获取累计数据
        Map<String, Object> orderStats = orderService.getCumulativeStatsFromOrders(userId);

        // 总累计里程数
        BigDecimal totalMileage = (BigDecimal) orderStats.get("totalMileage");
        // 总累计pos余额
        BigDecimal totalPosAmount = (BigDecimal) orderStats.get("totalPosAmount");
        // 累计出勤天数（按actual_return_time去重，一天只算一次）
        Integer consecutiveWorkDays = orderService.countCompletedWorkDaysByDriverId(userId);
        // 累计换电次数 - 从订单表汇总
        Integer totalPowerSwapCount = orderService.countTotalPowerSwapByDriverId(userId);
        // 累计充电次数 - 从充电记录表汇总
        Integer totalChargingCount = vehicleChargeService.countTotalChargingByDriverId(userId);
        // 连续安全驾驶里程 - 从summary表查询
        Integer continuousSafeMileage = 0;
        DriverRwbSummary summary = rwbSummaryService.getByDriverIdAndDate(userId, LocalDate.now().minusDays(1).toString());
        if (summary != null && summary.getContinuousSafeMileage() != null) {
            continuousSafeMileage = summary.getContinuousSafeMileage().intValue();
        }


        // 获取质素评分记录（用于计算月均出勤班数，包含当月）
        List<DriverQualityScoreSummary> qualitySummaryList = qualityScoreSummaryService.listByDriverId(userId);
        String currentMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        if (qualitySummaryList != null) {
            // 过滤掉scoreMonth为空或未来的月份（当月之后的月份不计算）
            final String finalCurrentMonth = currentMonth;
            qualitySummaryList = qualitySummaryList.stream()
                    .filter(s -> s.getScoreMonth() != null && s.getScoreMonth().compareTo(finalCurrentMonth) <= 0)
                    .collect(Collectors.toList());
        }
        // 月均出勤班数 = 累计出勤次数 / 月数（含当月）
        // 按月份去重计算月份数，而不是按记录数
        int monthCount = 0;
        if (qualitySummaryList != null && !qualitySummaryList.isEmpty()) {
            monthCount = qualitySummaryList.stream()
                    .map(DriverQualityScoreSummary::getScoreMonth)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList()).size();
        }
        // 如果没有历史记录，但有出勤天数，则当月算1个月
        if (monthCount == 0 && consecutiveWorkDays > 0) {
            monthCount = 1;
        }
        // 当月出勤天数（按actual_return_time去重）
        int monthlyAvgShifts = orderService.countCurrentMonthWorkDaysByDriverId(userId);

        // 构建响应数据
        Map<String, Object> responseData = new HashMap<>();
        // totalMileage: 总累计里程数(km)，从订单表汇总
        responseData.put("totalMileage", totalMileage);
        // totalPosAmount: 总累计POS交易额(HKD)，从订单表汇总
        responseData.put("totalPosAmount", totalPosAmount);


        // consecutiveWorkDays: 连续出勤天数（已完成订单数）
        responseData.put("consecutiveWorkDays", consecutiveWorkDays);
        // totalPowerSwapCount: 累计换电次数，从订单表汇总
        responseData.put("totalPowerSwapCount", totalPowerSwapCount);
        // totalChargingCount: 累计充电次数，从充电记录表汇总
        responseData.put("totalChargingCount", totalChargingCount);
        // continuousSafeMileage: 连续安全驾驶里程(km)
        responseData.put("continuousSafeMileage", continuousSafeMileage);

        // monthlyAvgShifts: 当月出勤天数
        responseData.put("monthlyAvgShifts", monthlyAvgShifts);

        // totalQualityScore: 总素质评分，从 driver_quality_score_monthly 表获取月度总分的平均值
        BigDecimal totalQualityScore = qualityScoreMonthlyService.calculateAverageMonthlyQualityScore(userId);
        responseData.put("totalQualityScore", totalQualityScore);

        return AppResult.success(responseData);
    }



    @GetMapping("/getMonthlyStats")
    @Operation(summary = "获取月维度数据-(获取前两个月数据-主要用于判断用户降级警告)")
    public AppResult<Map<String , Object>> getMonthlyStats(){
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        List<DriverMonthlyStatsResponse> driverMonthlyStatsResponse = rwbSummaryService.twoMonthlyStats(userId);
        List<DriverTodayStatsResponse> todayStatsResponse = rwbSummaryService.toDayStatsList(userId);
        // 构建响应数据
        Map<String, Object> responseData = new HashMap<>();
        //获取前两个月数据
        responseData.put("twoMonthlyStatsResponse", driverMonthlyStatsResponse);
        //获取当月数据
        responseData.put("todayStatsResponse", todayStatsResponse);

        return AppResult.success(responseData);
    }

}