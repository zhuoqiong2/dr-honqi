package com.dr.driver.app.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dr.driver.common.common.constant.SysDictCodeConstant;
import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.service.entity.DriverLevelConfig;
import com.dr.driver.service.entity.DriverRwbCalcRuleConfig;
import com.dr.driver.service.entity.DriverRwbSummary;
import com.dr.driver.service.entity.DriverQualityScoreSummary;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.entity.DriverVehicleOrder;
import com.dr.driver.service.entity.VehicleCharge;
import com.dr.driver.service.service.AppRwbService;
import com.dr.driver.service.service.DriverLevelConfigService;
import com.dr.driver.service.service.DriverRwbSummaryService;
import com.dr.driver.service.service.DriverQualityScoreSummaryService;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.SysDictService;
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
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import com.dr.driver.service.entity.DriverQualityCoefficientConfig;
import com.dr.driver.service.service.DriverQualityCoefficientConfigService;
import java.util.Map;

/**
 * RWB结算 App 端 Controller
 */
@Slf4j
@RestController
@RequestMapping("/rwb")
@Tag(name = "RWB结算")
@RequiredArgsConstructor
public class AppRwbController {

    private final AppRwbService appRwbService;
    private final DriverRwbSummaryService rwbSummaryService;
    private final DriverQualityScoreSummaryService qualityScoreSummaryService;
    private final DriverUserService driverUserService;
    private final DriverLevelConfigService levelConfigService;
    private final DriverQualityCoefficientConfigService qualityCoefficientConfigService;
    private final SysDictService sysDictService;
    private final OrderService orderService;
    private final VehicleChargeService vehicleChargeService;

    @GetMapping("/rule-config")
    @Operation(summary = "根据规则ID查询RWB配置规则")
    public AppResult<DriverRwbCalcRuleConfig> getRuleConfig(
            @Parameter(description = "RWB规则ID") @RequestParam(required = false) String ruleIdStr) {
        Integer ruleId = null;
        try {
            ruleId = Integer.valueOf(ruleIdStr);
        } catch (NumberFormatException e) {
            log.warn("RWB规则ID参数格式错误: {}", ruleIdStr);
            return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "RWB规则ID参数格式错误");
        }
        try {
            DriverRwbCalcRuleConfig result = appRwbService.getRuleConfig(ruleId);
            return AppResult.success(result);
        } catch (Exception e) {
            log.error("根据规则ID查询RWB配置规则失败", e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    @GetMapping("/all-rule-configs")
    @Operation(summary = "获取所有启用的RWB配置规则")
    public AppResult<List<DriverRwbCalcRuleConfig>> getAllRuleConfigs() {
        try {
            List<DriverRwbCalcRuleConfig> result = appRwbService.getAllRuleConfigs();
            return AppResult.success(result);
        } catch (Exception e) {
            log.error("获取所有启用的RWB配置规则失败", e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    @GetMapping("/daily-detail")
    @Operation(summary = "获取今日RWB明细")
    public AppResult<Map<String, Object>> getDailyRwbDetail() {
        try {
            Long driverId = AppUserContext.getCurrentUserId();
            if (driverId == null) {
                log.warn("未找到当前用户信息");
                return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
            }

            // 获取司机信息
            DriverUser driver = driverUserService.getById(driverId);
            if (driver == null) {
                log.error("用户不存在，driverId: {}", driverId);
                return AppResult.fail(ResultCodeEnum.USER_NOT_FOUND);
            }

            // 获取昨日RWB记录（当天执行的是前一天的）
            LocalDate yesterday = LocalDate.now().minusDays(1);
            DriverRwbSummary dailyRwb = rwbSummaryService.getByDriverIdAndDate(driverId, yesterday.toString());

            // 构建响应数据
            Map<String, Object> result = new HashMap<>();

            // 司机基本信息
            result.put("driverId", driverId);
            result.put("driverName", driver.getRealName() != null ? driver.getRealName() : driver.getNickName());
            result.put("level", driver.getLevel());
            // 从数据库获取等级名称
            String levelName = "普通司机";
            DriverLevelConfig levelConfig = levelConfigService.getByLevel(driver.getLevel());
            if (levelConfig != null && levelConfig.getLevelName() != null) {
                levelName = levelConfig.getLevelName();
            }
            result.put("levelName", levelName);

            // RWB钱包信息
            BigDecimal rwbBalance = driver.getRwbBalance() != null ? driver.getRwbBalance() : BigDecimal.ZERO;
            result.put("rwbBalance", rwbBalance);

            // 昨日RWB明细
            if (dailyRwb != null) {
                result.put("calculateDate", dailyRwb.getCalculateDate());
                result.put("mileage", dailyRwb.getMileage() != null ? dailyRwb.getMileage() : BigDecimal.ZERO);
                result.put("posAmount", dailyRwb.getPosAmount() != null ? dailyRwb.getPosAmount() : BigDecimal.ZERO);
                result.put("posCount", dailyRwb.getPosCount() != null ? dailyRwb.getPosCount() : 0);
                result.put("batterySwapCount", dailyRwb.getSwapCount() != null ? dailyRwb.getSwapCount() : 0);
                // compositeScore从quality_score_summary表查
                DriverQualityScoreSummary qualitySummary = qualityScoreSummaryService.getByDriverIdAndDate(driverId, yesterday.toString());
                BigDecimal compositeScore = qualitySummary != null && qualitySummary.getTotalQualityScore() != null
                        ? qualitySummary.getTotalQualityScore() : BigDecimal.ZERO;
                result.put("compositeScore", compositeScore);
                result.put("qualityCoefficient", dailyRwb.getQualityCoefficient() != null ? dailyRwb.getQualityCoefficient() : BigDecimal.ONE);
                result.put("qualityCoefficientText", getQualityCoefficientText(compositeScore));
                result.put("levelMultiplier", dailyRwb.getLevelMultiplier() != null ? dailyRwb.getLevelMultiplier() : BigDecimal.ONE);

                // RWB明细
                BigDecimal mileageMining = dailyRwb.getMileageMiningRwb() != null ? BigDecimal.valueOf(dailyRwb.getMileageMiningRwb()) : BigDecimal.ZERO;
                BigDecimal posMining = dailyRwb.getPosMiningRwb() != null ? BigDecimal.valueOf(dailyRwb.getPosMiningRwb()) : BigDecimal.ZERO;
                BigDecimal batterySwapReward = dailyRwb.getBatterySwapRewardRwb() != null ? BigDecimal.valueOf(dailyRwb.getBatterySwapRewardRwb()) : BigDecimal.ZERO;
                BigDecimal achievementReward = dailyRwb.getAchievementRewardRwb() != null ? BigDecimal.valueOf(dailyRwb.getAchievementRewardRwb()) : BigDecimal.ZERO;
                BigDecimal totalRwb = dailyRwb.getTotalOutputRwb() != null ? dailyRwb.getTotalOutputRwb() : BigDecimal.ZERO;

                result.put("mileageMiningRwb", mileageMining);
                result.put("posMiningRwb", posMining);
                result.put("batterySwapRewardRwb", batterySwapReward);
                result.put("achievementRewardRwb", achievementReward);
                result.put("totalRwb", totalRwb);

                // 推送通知消息（小噪音原则）
                int totalRwbInt = totalRwb.setScale(0, java.math.RoundingMode.HALF_UP).intValue();
                result.put("notificationMessage", "今日 RWB 已入帐：" + totalRwbInt + " RWB");
                result.put("rwbDetailMessage", "里程挖矿：" + mileageMining + " RWB | POS交易：" + posMining + " RWB | 换电：" + batterySwapReward + " RWB");
            } else {
                // 无记录时返回空数据
                result.put("calculateDate", yesterday);
                result.put("mileage", BigDecimal.ZERO);
                result.put("posAmount", BigDecimal.ZERO);
                result.put("posCount", 0);
                result.put("batterySwapCount", 0);
                result.put("compositeScore", BigDecimal.ZERO);
                result.put("qualityCoefficient", BigDecimal.ONE);
                result.put("qualityCoefficientText", getQualityCoefficientText(null));
                result.put("levelMultiplier", BigDecimal.ONE);
                result.put("mileageMiningRwb", BigDecimal.ZERO);
                result.put("posMiningRwb", BigDecimal.ZERO);
                result.put("batterySwapRewardRwb", BigDecimal.ZERO);
                result.put("achievementRewardRwb", BigDecimal.ZERO);
                result.put("totalRwb", BigDecimal.ZERO);
                result.put("notificationMessage", "今日暂无RWB入帐");
                result.put("rwbDetailMessage", "");
            }

            return AppResult.success(result);
        } catch (Exception e) {
            log.error("获取今日RWB明细失败", e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    @GetMapping("/daily-list")
    @Operation(summary = "获取RWB日报列表")
    public AppResult<List<DriverRwbSummary>> getDailyList(
            @Parameter(description = "日期，格式YYYY-MM-DD，不传则查询最近30天") @RequestParam(required = false) String calculateDate) {
        try {
            Long driverId = AppUserContext.getCurrentUserId();
            if (driverId == null) {
                log.warn("未找到当前用户信息");
                return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
            }

            List<DriverRwbSummary> result;
            if (calculateDate != null && !calculateDate.isEmpty()) {
                // 查询指定日期的记录
                DriverRwbSummary summary = rwbSummaryService.getByDriverIdAndDate(driverId, calculateDate);
                result = summary != null ? Collections.singletonList(summary) : Collections.emptyList();
            } else {
                // 查询所有记录
                result = rwbSummaryService.listByDriverId(driverId);
            }
            return AppResult.success(result);
        } catch (Exception e) {
            log.error("获取RWB日报列表失败", e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    @GetMapping("/quality-daily-list")
    @Operation(summary = "获取质素评分日报列表")
    public AppResult<List<DriverQualityScoreSummary>> getQualityDailyList(
            @Parameter(description = "日期，格式YYYY-MM-DD，不传则查询所有") @RequestParam(required = false) String calculateDate) {
        try {
            Long driverId = AppUserContext.getCurrentUserId();
            if (driverId == null) {
                log.warn("未找到当前用户信息");
                return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
            }

            List<DriverQualityScoreSummary> result;
            if (calculateDate != null && !calculateDate.isEmpty()) {
                // 查询指定日期的记录
                DriverQualityScoreSummary summary = qualityScoreSummaryService.getByDriverIdAndDate(driverId, calculateDate);
                result = summary != null ? Collections.singletonList(summary) : Collections.emptyList();
            } else {
                // 查询所有记录
                result = qualityScoreSummaryService.listByDriverId(driverId);
            }
            return AppResult.success(result);
        } catch (Exception e) {
            log.error("获取质素评分日报列表失败", e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    @GetMapping("/daily-operation")
    @Operation(summary = "获取每日运营数据（实时）")
    public AppResult<Map<String, Object>> getDailyOperation() {
        try {
            Long driverId = AppUserContext.getCurrentUserId();
            if (driverId == null) {
                log.warn("未找到当前用户信息");
                return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
            }

            // 获取今日实时数据
            LocalDate today = LocalDate.now();
            String todayStr = today.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            LocalDateTime dayStart = today.atStartOfDay();
            LocalDateTime dayEnd = today.atTime(java.time.LocalTime.MAX);

            // 获取任务目标（从字典表）
            Map<String, Object> targets = new HashMap<>();
            targets.put("mileage", sysDictService.getDictValueInt(SysDictCodeConstant.DAILY_TARGET_MILEAGE, 100));
            targets.put("posCount", sysDictService.getDictValueInt(SysDictCodeConstant.DAILY_TARGET_POS_COUNT, 5));
            targets.put("posAmount", sysDictService.getDictValueInt(SysDictCodeConstant.DAILY_TARGET_POS_AMOUNT, 500));
            targets.put("batterySwap", sysDictService.getDictValueInt(SysDictCodeConstant.DAILY_TARGET_BATTERY_SWAP, 1));
            targets.put("environmentScore", sysDictService.getDictValueInt(SysDictCodeConstant.DAILY_TARGET_ENVIRONMENT_SCORE, 80));
            targets.put("safeDrivingScore", sysDictService.getDictValueInt(SysDictCodeConstant.DAILY_TARGET_SAFE_DRIVING_SCORE, 80));

            // ==================== 实时数据查询 ====================

            // 1. 从订单表实时获取今日行驶里程、POS交易数据
            BigDecimal todayMileage = BigDecimal.ZERO;
            BigDecimal todayPosAmount = BigDecimal.ZERO;
            int todayPosCount = 0;
            boolean hasAttendance = false;

            List<DriverVehicleOrder> todayOrders = orderService.lambdaQuery()
                    .eq(DriverVehicleOrder::getDriverId, driverId)
                    .ge(DriverVehicleOrder::getActualPickupTime, dayStart)
                    .le(DriverVehicleOrder::getActualPickupTime, dayEnd)
                    .list();

            if (todayOrders != null && !todayOrders.isEmpty()) {
                hasAttendance = true;
                for (DriverVehicleOrder order : todayOrders) {
                    if (order.getDrivingMileage() != null) {
                        todayMileage = todayMileage.add(order.getDrivingMileage());
                    }
                    if (order.getPosMoneyTotal() != null) {
                        todayPosAmount = todayPosAmount.add(order.getPosMoneyTotal());
                    }
                    if (order.getPosCount() != null) {
                        todayPosCount += order.getPosCount();
                    }
                }
            }

            // 2. 从充电记录表实时获取今日换电次数
            int todayBatterySwapCount = 0;
            LambdaQueryWrapper<VehicleCharge> wrapper =
                    new LambdaQueryWrapper<>();
            wrapper.eq(VehicleCharge::getDriverId, driverId);
            wrapper.ge(VehicleCharge::getOrderTime, dayStart);
            wrapper.le(VehicleCharge::getOrderTime, dayEnd);
            todayBatterySwapCount = (int) vehicleChargeService.count(wrapper);

            // 3. 获取今日素质评分（如果没有，使用昨日数据）
            DriverQualityScoreSummary qualityScore = qualityScoreSummaryService.getByDriverIdAndDate(driverId, todayStr);
            if (qualityScore == null) {
                // 如果今日没有，使用昨日数据
                LocalDate yesterday = today.minusDays(1);
                String yesterdayStr = yesterday.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                qualityScore = qualityScoreSummaryService.getByDriverIdAndDate(driverId, yesterdayStr);
            }

            // ==================== 构建返回数据 ====================

            Map<String, Object> result = new HashMap<>();

            // 1. 车载设备 - 今日行驶里程
            Map<String, Object> mileageData = new HashMap<>();
            mileageData.put("target", targets.get("mileage"));
            mileageData.put("actual", todayMileage.intValue());
            mileageData.put("unit", "km");
            mileageData.put("completed", todayMileage.intValue() >= (Integer) targets.get("mileage"));
            result.put("mileage", mileageData);

            // 2. POS系统 - 电子支付交易
            Map<String, Object> posData = new HashMap<>();
            posData.put("countTarget", targets.get("posCount"));
            posData.put("countActual", todayPosCount);
            posData.put("amountTarget", targets.get("posAmount"));
            posData.put("amountActual", todayPosAmount.intValue());
            posData.put("amountUnit", "HKD");
            posData.put("countCompleted", todayPosCount >= (Integer) targets.get("posCount"));
            posData.put("amountCompleted", todayPosAmount.intValue() >= (Integer) targets.get("posAmount"));
            result.put("pos", posData);

            // 3. 换电站系统 - 换电次数
            Map<String, Object> batterySwapData = new HashMap<>();
            batterySwapData.put("target", targets.get("batterySwap"));
            batterySwapData.put("actual", todayBatterySwapCount);
            batterySwapData.put("completed", todayBatterySwapCount >= (Integer) targets.get("batterySwap"));
            result.put("batterySwap", batterySwapData);

            // 4. 打卡系统 - 出勤状态
            Map<String, Object> attendanceData = new HashMap<>();
            attendanceData.put("status", hasAttendance ? "已出勤" : "未出勤");
            attendanceData.put("checked", hasAttendance);
            result.put("attendance", attendanceData);

            // 5. 感应器 - 车厢环境评分
            Map<String, Object> environmentData = new HashMap<>();
            environmentData.put("target", targets.get("environmentScore"));
            environmentData.put("actual", qualityScore != null && qualityScore.getCarEnvironmentScore() != null ? qualityScore.getCarEnvironmentScore() : 0);
            environmentData.put("completed", qualityScore != null && qualityScore.getCarEnvironmentScore() != null && qualityScore.getCarEnvironmentScore() >= (Integer) targets.get("environmentScore"));
            result.put("environmentScore", environmentData);

            // 6. 车载设备 - 安全驾驶评分
            Map<String, Object> safeDrivingData = new HashMap<>();
            safeDrivingData.put("target", targets.get("safeDrivingScore"));
            safeDrivingData.put("actual", qualityScore != null && qualityScore.getSafeDrivingScore() != null ? qualityScore.getSafeDrivingScore() : 0);
            safeDrivingData.put("completed", qualityScore != null && qualityScore.getSafeDrivingScore() != null && qualityScore.getSafeDrivingScore() >= (Integer) targets.get("safeDrivingScore"));
            result.put("safeDrivingScore", safeDrivingData);

            // 汇总完成任务数
            int completedCount = 0;
            if ((Boolean) mileageData.get("completed")) completedCount++;
            if ((Boolean) posData.get("countCompleted") && (Boolean) posData.get("amountCompleted")) completedCount++;
            else if ((Boolean) posData.get("countCompleted") || (Boolean) posData.get("amountCompleted")) completedCount += 0.5;
            if ((Boolean) batterySwapData.get("completed")) completedCount++;
            if ((Boolean) attendanceData.get("checked")) completedCount++;
            if ((Boolean) environmentData.get("completed")) completedCount++;
            if ((Boolean) safeDrivingData.get("completed")) completedCount++;

            result.put("totalTasks", 6);
            result.put("completedTasks", completedCount);
            result.put("calculateDate", todayStr);

            return AppResult.success(result);
        } catch (Exception e) {
            log.error("获取每日运营数据失败", e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 获取质素系数对应的评级文字（从数据库获取）
     */
    private String getQualityCoefficientText(BigDecimal compositeScore) {
        try {
            DriverQualityCoefficientConfig config = qualityCoefficientConfigService.getByScore(compositeScore);
            if (config != null) {
                String level = config.getLevel();
                BigDecimal coefficient = config.getCoefficient();
                if (level != null && coefficient != null) {
                    return level + " (" + coefficient + "x)";
                }
            }
        } catch (Exception e) {
            log.warn("获取质素系数描述失败: {}", e.getMessage());
        }
        // 默认返回标准
        return "标准 (1.00x)";
    }
}
