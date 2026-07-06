package com.dr.driver.service.service.impl;

import com.dr.driver.common.common.dto.response.app.AchievementDataResponse;
import com.dr.driver.common.common.dto.response.app.MonthlyRatioDetail;
import com.dr.driver.common.common.enums.AchievementCalcTypeEnum;
import com.dr.driver.service.entity.*;
import com.dr.driver.service.mapper.DriverVehicleOrderMapper;
import com.dr.driver.service.mapper.DriverRwbDailyMapper;
import com.dr.driver.service.mapper.VehicleChargeMapper;
import com.dr.driver.service.service.AchievementDataService;
import com.dr.driver.service.service.AchievementConfigService;
import com.dr.driver.service.service.AchievementProgressService;
import com.dr.driver.service.service.DriverCumulativeDataService;
import com.dr.driver.service.service.DriverMonthlyStatsService;
import com.dr.driver.service.service.DriverRwbDailyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AchievementDataServiceImpl implements AchievementDataService {

    private final AchievementConfigService achievementConfigService;
    private final AchievementProgressService achievementProgressService;
    private final DriverCumulativeDataService driverCumulativeDataService;
    private final DriverMonthlyStatsService driverMonthlyStatsService;
    private final DriverRwbDailyService driverRwbDailyService;
    private final VehicleChargeMapper vehicleChargeMapper;
    private final DriverVehicleOrderMapper driverVehicleOrderMapper;
    private final DriverRwbDailyMapper driverRwbDailyMapper;

    @Override
    public List<AchievementDataResponse> getAchievementData(Long driverId) {
        // 获取所有成就配置
        List<AchievementConfig> configs = achievementConfigService.getAllActiveAchievements();

        // 获取用户的成就进度
        Map<String, AchievementProgress> progressMap =
                achievementProgressService.getByDriverId(driverId).stream()
                        .collect(Collectors.toMap(
                                com.dr.driver.service.entity.AchievementProgress::getAchievementCode,
                                p -> p));

        // 获取用户累计数据
        DriverCumulativeData cumulativeData = driverCumulativeDataService.getByDriverId(driverId);

        // 获取近12个月的月度统计（用于连续N月和全年计算）
        List<DriverMonthlyStats> monthlyStatsList = getRecentMonthlyStats(driverId, 12);

        // 获取近N天的每日数据（用于按天计算）
        // 找出需要按天计算的成就中 targetValue 最大的值（连续天数需要的天数）
        int maxRequiredDays = configs.stream()
                .filter(c -> "daily".equals(c.getCalcType()))
                .mapToInt(c -> c.getTargetValue() != null ? c.getTargetValue() : 30)
                .max()
                .orElse(30);
        // 最少查询30天，确保能覆盖历史连续数据
        maxRequiredDays = Math.max(maxRequiredDays, 30);
        List<DriverRwbDaily> dailyStatsList = getRecentDailyStats(driverId, maxRequiredDays);

        // 构建返回数据
        List<AchievementDataResponse> result = new ArrayList<>();
        for (AchievementConfig config : configs) {
            AchievementDataResponse response = buildAchievementDataResponse(
                    driverId, config, progressMap.get(config.getAchievementCode()),
                    cumulativeData, monthlyStatsList, dailyStatsList);
            result.add(response);
        }

        return result;
    }

    @Override
    public AchievementDataResponse getAchievementDataByCode(Long driverId, String achievementCode) {
        AchievementConfig config = achievementConfigService.getByCode(achievementCode);
        if (config == null) {
            return null;
        }

        com.dr.driver.service.entity.AchievementProgress progress =
                achievementProgressService.getByDriverIdAndCode(driverId, achievementCode);

        DriverCumulativeData cumulativeData = driverCumulativeDataService.getByDriverId(driverId);
        List<DriverMonthlyStats> monthlyStatsList = getRecentMonthlyStats(driverId, 12);
        List<DriverRwbDaily> dailyStatsList = getRecentDailyStats(driverId, 30);

        return buildAchievementDataResponse(driverId, config, progress, cumulativeData, monthlyStatsList, dailyStatsList);
    }

    @Override
    public boolean canClaimAchievement(Long driverId, String achievementCode) {
        // 获取成就配置
        AchievementConfig config = achievementConfigService.getByCode(achievementCode);
        if (config == null) {
            return false;
        }

        // 获取用户进度
        com.dr.driver.service.entity.AchievementProgress progress =
                achievementProgressService.getByDriverIdAndCode(driverId, achievementCode);

        // 如果已领取，不可以再次领取
        if (progress != null && progress.getStatus() == 2) {
            return false;
        }

        // 获取用户数据
        DriverCumulativeData cumulativeData = driverCumulativeDataService.getByDriverId(driverId);
        List<DriverMonthlyStats> monthlyStatsList = getRecentMonthlyStats(driverId, 12);
        List<DriverRwbDaily> dailyStatsList = getRecentDailyStats(driverId, 30);

        // 计算当前值
        Integer currentValue = calculateCurrentValue(driverId, config, cumulativeData, monthlyStatsList, dailyStatsList);
        Integer targetValue = config.getTargetValue();
        Integer requiredMonths = config.getRequiredMonths();
        AchievementCalcTypeEnum calcType = AchievementCalcTypeEnum.fromCode(config.getCalcType());

        // 达标判断
        if (currentValue == null || targetValue == null) {
            return false;
        }

        // 数码先锋类（category=4，按月计算）的特殊判断
        if (config.getCategory() == 4 && calcType.isMonthly()) {
            // 连续类型（consecutive）和年度类型（annual）：最长连续达标月数 >= requiredMonths
            if (calcType.isConsecutive() || calcType.isAnnual()) {
                return currentValue >= requiredMonths;
            }
            // 单月类型（single）：只要有数据就达标
            if (calcType.isSingle()) {
                return currentValue > 0;
            }
        }

        // 其他成就：直接比较currentValue和targetValue
        return currentValue >= targetValue;
    }

    /**
     * 获取近N个月的月度统计（包含当前月）
     * 先查询所有月份数据，再构建列表
     */
    private List<DriverMonthlyStats> getRecentMonthlyStats(Long driverId, int months) {
        // 先查询用户所有月份的数据
        List<Map<String, Object>> allMonthData = driverVehicleOrderMapper.sumPosAndCashCountByDriverIdAllMonths(driverId);
        log.info("getRecentMonthlyStats查询结果: driverId={}, allMonthData={}", driverId, allMonthData);
        // 转换为Map方便快速查找
        Map<String, Map<String, Object>> monthDataMap = new HashMap<>();
        if (allMonthData != null) {
            for (Map<String, Object> data : allMonthData) {
                String month = (String) data.get("month");
                if (month != null) {
                    monthDataMap.put(month, data);
                }
            }
        }

        List<DriverMonthlyStats> result = new ArrayList<>();
        LocalDate now = LocalDate.now();
        // 从1开始，排除当前月（当前月可能没有完整数据）
        for (int i = 1; i <= months; i++) {
            String month = now.minusMonths(i).format(DateTimeFormatter.ofPattern("yyyyMM"));
            // 从查询结果中获取当月数据
            DriverMonthlyStats stats = buildMonthlyStatsFromData(driverId, month, monthDataMap.get(month));
            result.add(stats);
        }
        log.info("getRecentMonthlyStats最终结果: driverId={}, result中各月份数据:", driverId);
        for (DriverMonthlyStats s : result) {
            log.info("  month={}, posCount={}, cashCount={}", s.getStatisticsMonth(), s.getMonthlyPosAmount(), s.getMonthlyPowerSwapCount());
        }
        return result;
    }

    /**
     * 根据查询数据构建月度统计对象
     */
    private DriverMonthlyStats buildMonthlyStatsFromData(Long driverId, String month, Map<String, Object> monthData) {
        DriverMonthlyStats stats = new DriverMonthlyStats();
        stats.setDriverId(driverId);
        stats.setStatisticsMonth(month);

        if (monthData != null) {
            // 从查询结果中获取POS次数和现金次数
            Object posCountObj = monthData.get("posCount");
            Object cashCountObj = monthData.get("cashCount");

            int posCount = posCountObj != null ? ((Number) posCountObj).intValue() : 0;
            int cashCount = cashCountObj != null ? ((Number) cashCountObj).intValue() : 0;

            // 存储到monthlyPosAmount字段（临时使用，實際應該新增字段）
            stats.setMonthlyPosAmount(BigDecimal.valueOf(posCount));
            // 临时使用monthlyPowerSwapCount存储cashCount
            stats.setMonthlyPowerSwapCount(cashCount);
        } else {
            stats.setMonthlyPosAmount(BigDecimal.ZERO);
            stats.setMonthlyPowerSwapCount(0);
        }

        return stats;
    }

    /**
     * 从订单表汇总月度数据（兼容旧方法）
     */
    private DriverMonthlyStats calculateMonthlyStatsFromOrders(Long driverId, String month) {
        try {
            // 从订单表汇总里程和POS
            BigDecimal mileage = driverVehicleOrderMapper.sumTotalMileageByDriverIdAndMonth(driverId, month);
            BigDecimal posAmount = driverVehicleOrderMapper.sumTotalPosAmountByDriverIdAndMonth(driverId, month);
            Integer posCount = driverVehicleOrderMapper.sumPosCountByDriverIdAndMonth(driverId, month);

            // 从充电表汇总当月换电次数
            Integer swapCount = vehicleChargeMapper.countPowerSwapByDriverIdAndMonth(driverId, month);

            DriverMonthlyStats stats = new DriverMonthlyStats();
            stats.setDriverId(driverId);
            stats.setStatisticsMonth(month);
            // 无数据时返回0，不返回null
            stats.setMonthlyMileage(mileage != null ? mileage : BigDecimal.ZERO);
            stats.setMonthlyPosAmount(posAmount != null ? posAmount : BigDecimal.ZERO);
            stats.setMonthlyPowerSwapCount(swapCount != null ? swapCount : 0);
            return stats;
        } catch (Exception e) {
            log.error("汇总月度数据失败: driverId={}, month={}, error={}", driverId, month, e.getMessage());
            // 出错时也返回空对象
            DriverMonthlyStats stats = new DriverMonthlyStats();
            stats.setDriverId(driverId);
            stats.setStatisticsMonth(month);
            stats.setMonthlyMileage(BigDecimal.ZERO);
            stats.setMonthlyPosAmount(BigDecimal.ZERO);
            stats.setMonthlyPowerSwapCount(0);
            return stats;
        }
    }

    /**
     * 获取近N天的每日统计
     */
    private List<DriverRwbDaily> getRecentDailyStats(Long driverId, int days) {
        List<DriverRwbDaily> result = new ArrayList<>();
        LocalDate now = LocalDate.now();
        for (int i = 1; i <= days; i++) {
            LocalDate date = now.minusDays(i);
            DriverRwbDaily daily = driverRwbDailyService.getByDriverIdAndDate(driverId, date);
            if (daily != null) {
                result.add(daily);
            }
        }
        return result;
    }

    /**
     * 构建成就数据响应
     */
    private AchievementDataResponse buildAchievementDataResponse(
            Long driverId,
            AchievementConfig config,
            com.dr.driver.service.entity.AchievementProgress progress,
            DriverCumulativeData cumulativeData,
            List<DriverMonthlyStats> monthlyStatsList,
            List<DriverRwbDaily> dailyStatsList) {

        AchievementDataResponse response = new AchievementDataResponse();
        response.setAchievementCode(config.getAchievementCode());
        response.setAchievementName(config.getAchievementName());
        response.setCategory(config.getCategory());
        response.setTargetValue(config.getTargetValue() != null ? config.getTargetValue() : 0);
        response.setRwbReward(config.getRwbReward() != null ? config.getRwbReward() : 0);
        response.setCalcType(config.getCalcType());
        response.setRequiredMonths(config.getRequiredMonths() != null ? config.getRequiredMonths() : 0);

        // 根据配置的计算类型计算 currentValue
        Integer currentValue = calculateCurrentValue(driverId, config, cumulativeData, monthlyStatsList, dailyStatsList);
        // 确保 null 返回 0
        response.setCurrentValue(currentValue != null ? currentValue : 0);

        // 领取状态（从achievement_progress表获取）
        if (progress != null) {
            response.setStatus(progress.getStatus());
        } else {
            response.setStatus(0); // 进行中
        }

        // 数码先锋类(category=4)：添加每月占比详情（只包含连续达标的月份）
        if (config.getCategory() == 4 && monthlyStatsList != null && !monthlyStatsList.isEmpty()) {
            int targetValue = config.getTargetValue() != null ? config.getTargetValue() : 0;

            // 先计算每个月的占比
            List<Map.Entry<String, Integer>> monthlyRatios = new ArrayList<>();
            for (DriverMonthlyStats stats : monthlyStatsList) {
                if (stats == null || stats.getStatisticsMonth() == null) {
                    continue;
                }
                int posCount = stats.getMonthlyPosAmount() != null ? stats.getMonthlyPosAmount().intValue() : 0;
                int cashCount = stats.getMonthlyPowerSwapCount() != null ? stats.getMonthlyPowerSwapCount() : 0;
                int total = posCount + cashCount;

                if (total > 0) {
                    int ratio = BigDecimal.valueOf(posCount)
                            .divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100))
                            .intValue();
                    monthlyRatios.add(new AbstractMap.SimpleEntry<>(stats.getStatisticsMonth(), ratio));
                }
            }

            // 找最长连续达标的月份
            int maxQualified = 0;
            int currentQualified = 0;
            int maxEndIndex = 0;
            int currentEndIndex = 0;

            for (int i = 0; i < monthlyRatios.size(); i++) {
                int ratio = monthlyRatios.get(i).getValue();
                if (ratio >= targetValue) {
                    currentQualified++;
                    currentEndIndex = i;
                    if (currentQualified > maxQualified) {
                        maxQualified = currentQualified;
                        maxEndIndex = currentEndIndex;
                    }
                } else {
                    currentQualified = 0;
                }
            }

            // 只添加连续达标的月份
            List<MonthlyRatioDetail> details = new ArrayList<>();
            int startIndex = maxEndIndex - maxQualified + 1;
            for (int i = startIndex; i <= maxEndIndex; i++) {
                Map.Entry<String, Integer> entry = monthlyRatios.get(i);
                MonthlyRatioDetail detail = new MonthlyRatioDetail();
                detail.setMonth(entry.getKey());
                detail.setRatio(entry.getValue());
                detail.setQualified(true);
                details.add(detail);
            }
            response.setMonthlyDetails(details);
        }

        return response;
    }

    /**
     * 根据成就配置计算当前值
     * 根据 calcType 和 requiredMonths 计算
     */
    private Integer calculateCurrentValue(Long driverId,
                                          AchievementConfig config,
                                          DriverCumulativeData cumulativeData,
                                          List<DriverMonthlyStats> monthlyStatsList,
                                          List<DriverRwbDaily> dailyStatsList) {
        Integer category = config.getCategory();
        AchievementCalcTypeEnum calcType = AchievementCalcTypeEnum.fromCode(config.getCalcType());
        Integer targetValue = config.getTargetValue(); // 目标值（天数/月数/百分比）
        Integer requiredMonths = config.getRequiredMonths(); // 连续月数（consecutive/annual用）

        // 根据 calcType 决定数据来源
        if (calcType.isDaily()) {
            // 按天计算 - 使用targetValue作为天数
            return calculateDailyAchievement(targetValue, driverId);
        }

        if (calcType.isCumulative() || category == 1 || category == 2 || category == 3) {
            // 累计数据 - 从订单表实时查询
            return getCurrentValueByCategory(driverId, cumulativeData, category);
        }

        if (calcType.isMonthly()) {
            // 按月计算（数码先锋类）- targetValue是达标阈值，requiredMonths是连续月数
            int consecutiveMonths = getConsecutiveMonths(calcType, requiredMonths);
            return calculateDigitalAchievement(driverId, config, monthlyStatsList, calcType, consecutiveMonths, targetValue);
        }

        return 0;
    }

    private static int getConsecutiveMonths(AchievementCalcTypeEnum calcType, Integer requiredMonths) {
        int consecutiveMonths;

        if (calcType.isSingle()) {
            // 单月：连续月数为1
            consecutiveMonths = 1;
        } else if (calcType.isConsecutive()) {
            // 连续：连续月数从requiredMonths获取
            consecutiveMonths = requiredMonths != null ? requiredMonths : 1;
        } else if (calcType.isAnnual()) {
            // 年度：最多12个月
            consecutiveMonths = requiredMonths != null ? requiredMonths : 12;
        } else {
            consecutiveMonths = 1;
        }
        return consecutiveMonths;
    }

    /**
     * 按天计算的成就 - 历史最长连续
     * 例如：连续N天纯换电
     * 从 vehicle_charge 表查询历史所有数据，计算最长连续天数
     */
    public Integer calculateDailyAchievement(Integer requiredDays, Long driverId) {
        if (driverId == null) {
            return 0;
        }

        // 1. 确定时间范围
        int maxDays = 365;
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(maxDays);
        LocalDate yesterday = today.minusDays(1);

        // 2. 调用 Mapper 查询（只返回达标的日期，且已按倒序排列）
        List<LocalDate> pureSwapDates = vehicleChargeMapper.selectPureSwapDates(
                driverId,
                startDate.atStartOfDay(),
                yesterday.atTime(LocalTime.MAX)
        );

        // 3. 计算最长连续天数
        if (pureSwapDates.isEmpty()) {
            return 0;
        }

        // 至少有一天（列表第一个元素）
        int maxConsecutive = getMaxConsecutive(pureSwapDates);

        // 4. 返回结果（限制不超过目标天数）
        int limit = (requiredDays != null) ? requiredDays : 90;
        return Math.min(maxConsecutive, limit);
    }

    private static int getMaxConsecutive(List<LocalDate> pureSwapDates) {
        int maxConsecutive = 1;
        int currentConsecutive = 1;

        // 因为 SQL 已经是 DESC 排序，我们只需要检查相邻两个日期是否相差 1 天
        for (int i = 1; i < pureSwapDates.size(); i++) {
            LocalDate prevDate = pureSwapDates.get(i - 1); // 前一天（在列表中是前一个元素）
            LocalDate currDate = pureSwapDates.get(i);     // 当前天

            // 如果 前一天 - 1天 == 当前天，说明是连续的
            if (prevDate.minusDays(1).equals(currDate)) {
                currentConsecutive++;
                maxConsecutive = Math.max(maxConsecutive, currentConsecutive);
            } else {
                // 断了，重置计数器
                currentConsecutive = 1;
            }
        }
        return maxConsecutive;
    }

    /**
     * 计算数码先锋类成就的当前值
     * - 单月：取最近一个月的POS占比
     * - 连续：计算最近N个月的平均POS占比
     * - 年度：计算所有月份的平均POS占比
     */
    private Integer calculateDigitalAchievement(Long driverId,
                                                AchievementConfig config,
                                                List<DriverMonthlyStats> monthlyStatsList,
                                                AchievementCalcTypeEnum calcType,
                                                Integer requiredMonths,
                                                Integer threshold) {
        int targetValue = threshold; // 达标阈值（POS占比）

        if (calcType.isSingle()) {
            // 单月：取最近一个有数据的月份的POS占比
            if (!monthlyStatsList.isEmpty()) {
                // 遍历找到最近有数据的月份
                for (DriverMonthlyStats stats : monthlyStatsList) {
                    if (stats != null && stats.getStatisticsMonth() != null) {
                        Integer posCount = stats.getMonthlyPosAmount() != null ? stats.getMonthlyPosAmount().intValue() : 0;
                        Integer cashCount = stats.getMonthlyPowerSwapCount() != null ? stats.getMonthlyPowerSwapCount() : 0;
                        if (posCount > 0 || cashCount > 0) {
                            log.info("单月取最近有数据的月份: driverId={}, month={}, posCount={}, cashCount={}",
                                    driverId, stats.getStatisticsMonth(), posCount, cashCount);
                            return calculatePosRatio(driverId, stats);
                        }
                    }
                }
                // 如果所有月份都没数据，返回0
                log.info("单月计算: driverId={}, 最近12个月都没有POS/Cash数据", driverId);
            }
            return 0;
        }

        if (calcType.isAnnual()) {
            // 年度（连续12个月）：检查连续N个月是否每个月都达标
            int required = requiredMonths != null ? requiredMonths : 12;
            return checkConsecutiveMonthsAllQualified(driverId, monthlyStatsList, required, targetValue);
        }

        if (calcType.isConsecutive()) {
            // 连续N月：检查最近N个月是否每个月都达标
            return checkConsecutiveMonthsAllQualified(driverId, monthlyStatsList, requiredMonths, targetValue);
        }

        return 0;
    }

    /**
     * 计算连续N个月的平均POS占比
     * 如果数据不足N个月，用已有数据除以N来计算平均
     * 例如：只有1个月数据，要求连续3个月，则用 1个月POS / 3
     * 修改：取最近有数据的月份，而不是固定取前N个月
     */
    private int calculateConsecutiveMonthsAvgPosRatio(Long driverId, List<DriverMonthlyStats> monthlyStatsList,
                                                       int requiredMonths) {
        if (monthlyStatsList.isEmpty() || requiredMonths <= 0) {
            return 0;
        }

        int totalPosCount = 0;
        int totalCashCount = 0;
        int validMonths = 0;

        // 找到最近有数据的月份
        List<DriverMonthlyStats> validStatsList = new ArrayList<>();
        for (DriverMonthlyStats stats : monthlyStatsList) {
            if (stats == null || stats.getStatisticsMonth() == null) {
                continue;
            }
            int posCount = stats.getMonthlyPosAmount() != null ? stats.getMonthlyPosAmount().intValue() : 0;
            int cashCount = stats.getMonthlyPowerSwapCount() != null ? stats.getMonthlyPowerSwapCount() : 0;
            if (posCount > 0 || cashCount > 0) {
                validStatsList.add(stats);
            }
        }

        // 如果requiredMonths=1（单月），取最近1个有数据的月份
        if (requiredMonths == 1) {
            if (!validStatsList.isEmpty()) {
                DriverMonthlyStats latest = validStatsList.get(0);
                int posCount = latest.getMonthlyPosAmount() != null ? latest.getMonthlyPosAmount().intValue() : 0;
                int cashCount = latest.getMonthlyPowerSwapCount() != null ? latest.getMonthlyPowerSwapCount() : 0;
                log.info("单月(连续)取最近有数据的月份: driverId={}, month={}, posCount={}, cashCount={}",
                        driverId, latest.getStatisticsMonth(), posCount, cashCount);
                return calculatePosRatio(driverId, latest);
            }
            return 0;
        }

        // requiredMonths > 1 时，使用有效月份数量（不补0）
        // 只用实际有数据的月份计算平均
        int actualMonths = Math.min(requiredMonths, validStatsList.size());
        for (int i = 0; i < actualMonths; i++) {
            DriverMonthlyStats stats = validStatsList.get(i);
            int posCount = stats.getMonthlyPosAmount() != null ? stats.getMonthlyPosAmount().intValue() : 0;
            int cashCount = stats.getMonthlyPowerSwapCount() != null ? stats.getMonthlyPowerSwapCount() : 0;
            totalPosCount += posCount;
            totalCashCount += cashCount;
            validMonths++;
        }

        // 如果有效月份为0，直接返回0
        if (validMonths == 0) {
            return 0;
        }

        int total = totalPosCount + totalCashCount;
        if (total <= 0) {
            return 0;
        }

        // 计算平均POS占比：按要求月份数来除
        // 例如：2个月数据 totalPos/totalCash = 1700/290 = 85%，要求3个月则 85%/3 = 28%
        int avgRatio = BigDecimal.valueOf(totalPosCount)
                .divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(requiredMonths), 4, RoundingMode.HALF_UP)
                .intValue();

        log.info("calculateConsecutiveMonthsAvgPosRatio: driverId={}, requiredMonths={}, validMonths={}, totalPosCount={}, totalCashCount={}, avgRatio={}",
                driverId, requiredMonths, validMonths, totalPosCount, totalCashCount, avgRatio);

        return avgRatio;
    }

    /**
     * 检查连续N个月是否每个月都达标
     * 返回最长连续达标月数
     * 例如：requiredMonths=3, targetValue=70，检查最长连续3个月都>=70%的月数
     */
    private int checkConsecutiveMonthsAllQualified(Long driverId, List<DriverMonthlyStats> monthlyStatsList,
                                                      int requiredMonths, int targetValue) {
        if (monthlyStatsList.isEmpty() || requiredMonths <= 0) {
            return 0;
        }

        // 找到所有有数据的月份
        List<DriverMonthlyStats> validStatsList = new ArrayList<>();
        for (DriverMonthlyStats stats : monthlyStatsList) {
            if (stats == null || stats.getStatisticsMonth() == null) {
                continue;
            }
            int posCount = stats.getMonthlyPosAmount() != null ? stats.getMonthlyPosAmount().intValue() : 0;
            int cashCount = stats.getMonthlyPowerSwapCount() != null ? stats.getMonthlyPowerSwapCount() : 0;
            if (posCount > 0 || cashCount > 0) {
                validStatsList.add(stats);
            }
        }

        if (validStatsList.isEmpty()) {
            return 0;
        }

        // 计算每个月的POS占比
        List<Integer> ratios = new ArrayList<>();
        for (DriverMonthlyStats stats : validStatsList) {
            int posCount = stats.getMonthlyPosAmount() != null ? stats.getMonthlyPosAmount().intValue() : 0;
            int cashCount = stats.getMonthlyPowerSwapCount() != null ? stats.getMonthlyPowerSwapCount() : 0;
            int total = posCount + cashCount;
            if (total > 0) {
                int ratio = BigDecimal.valueOf(posCount)
                        .divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100))
                        .intValue();
                ratios.add(ratio);
            }
        }

        // 滑动窗口：找最长连续达标的月数
        int maxQualified = 0;
        int currentQualified = 0;

        for (int ratio : ratios) {
            if (ratio >= targetValue) {
                currentQualified++;
                maxQualified = Math.max(maxQualified, currentQualified);
            } else {
                currentQualified = 0;
            }
        }

        log.info("检查最长连续达标月数: driverId={}, requiredMonths={}, targetValue={}, maxQualified={}",
                driverId, requiredMonths, targetValue, maxQualified);

        // 返回最长达标月数
        return maxQualified;
    }

    /**
     * 检查连续N个月是否平均达标（保留备用）
     */
    private boolean checkConsecutiveMonthsQualified(Long driverId, List<DriverMonthlyStats> monthlyStatsList,
                                                     int requiredMonths, int targetValue) {
        if (monthlyStatsList.isEmpty() || requiredMonths <= 0) {
            return false;
        }

        // 滑动窗口检查
        for (int i = 0; i <= monthlyStatsList.size() - requiredMonths; i++) {
            int totalPosCount = 0;
            int totalCashCount = 0;
            boolean hasData = false;

            // 计算窗口内所有月份的总和
            for (int j = i; j < i + requiredMonths; j++) {
                DriverMonthlyStats stats = monthlyStatsList.get(j);
                if (stats == null || stats.getStatisticsMonth() == null) {
                    continue;
                }

                int posCount = stats.getMonthlyPosAmount() != null ? stats.getMonthlyPosAmount().intValue() : 0;
                int cashCount = stats.getMonthlyPowerSwapCount() != null ? stats.getMonthlyPowerSwapCount() : 0;

                if (posCount > 0 || cashCount > 0) {
                    hasData = true;
                }
                totalPosCount += posCount;
                totalCashCount += cashCount;
            }

            int total = totalPosCount + totalCashCount;
            if (total > 0 && hasData) {
                int avgRatio = BigDecimal.valueOf(totalPosCount)
                        .divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100))
                        .intValue();

                log.info("连续N月检查: driverId={}, startMonth={}, months={}, avgRatio={}, targetValue={}",
                        driverId, monthlyStatsList.get(i).getStatisticsMonth(), requiredMonths, avgRatio, targetValue);

                if (avgRatio >= targetValue) {
                    return true; // 找到连续达标的月份
                }
            }
        }

        return false; // 没有找到连续达标的月份
    }

    /**
     * 计算所有月份的平均POS占比（使用缓存数据）
     * 如果数据不足12个月，用实际数据除以12来计算平均
     */
    private int calculateAveragePosRatio(Long driverId, List<DriverMonthlyStats> monthlyStatsList) {
        return calculateAveragePosRatio(driverId, monthlyStatsList, 12);
    }

    /**
     * 计算所有月份的平均POS占比
     * 修改：取最近有数据的月份，而不是固定取前requiredMonths个月
     */
    private int calculateAveragePosRatio(Long driverId, List<DriverMonthlyStats> monthlyStatsList, int requiredMonths) {
        if (monthlyStatsList.isEmpty() || requiredMonths <= 0) {
            return 0;
        }

        // 先找到所有有数据的月份
        List<DriverMonthlyStats> validStatsList = new ArrayList<>();
        for (DriverMonthlyStats stats : monthlyStatsList) {
            if (stats == null || stats.getStatisticsMonth() == null) {
                continue;
            }
            int posCount = stats.getMonthlyPosAmount() != null ? stats.getMonthlyPosAmount().intValue() : 0;
            int cashCount = stats.getMonthlyPowerSwapCount() != null ? stats.getMonthlyPowerSwapCount() : 0;
            if (posCount > 0 || cashCount > 0) {
                validStatsList.add(stats);
            }
        }

        if (validStatsList.isEmpty()) {
            return 0;
        }

        // 使用实际有数据的月份数量
        int validMonths = validStatsList.size();
        int totalPosCount = 0;
        int totalCashCount = 0;

        for (DriverMonthlyStats stats : validStatsList) {
            int posCount = stats.getMonthlyPosAmount() != null ? stats.getMonthlyPosAmount().intValue() : 0;
            int cashCount = stats.getMonthlyPowerSwapCount() != null ? stats.getMonthlyPowerSwapCount() : 0;
            totalPosCount += posCount;
            totalCashCount += cashCount;
        }

        int total = totalPosCount + totalCashCount;
        if (total <= 0) {
            return 0;
        }

        // 计算平均POS占比：实际总POS / 实际总数 * 100
        int avgRatio = BigDecimal.valueOf(totalPosCount)
                .divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .intValue();

        log.info("calculateAveragePosRatio: driverId={}, requiredMonths={}, validMonths={}, totalPosCount={}, totalCashCount={}, avgRatio={}",
                driverId, requiredMonths, validMonths, totalPosCount, totalCashCount, avgRatio);
        return avgRatio;
    }

    /**
     * 查找最大连续达标月数（使用滑动窗口计算平均POS占比）
     * 例如：需要连续3个月平均≥70%，则滑动窗口计算3个月的平均值
     */
    private int findMaxConsecutiveMonths(Long driverId, List<DriverMonthlyStats> monthlyStatsList,
                                          int requiredMonths, int targetValue) {
        if (monthlyStatsList.isEmpty() || requiredMonths <= 0) {
            return 0;
        }

        int maxConsecutive = 0;

        // 滑动窗口：每requiredMonths个月计算一次平均
        for (int i = 0; i <= monthlyStatsList.size() - requiredMonths; i++) {
            // 计算窗口内所有月份的POS总次数和现金总次数
            int windowPosCount = 0;
            int windowCashCount = 0;

            for (int j = i; j < i + requiredMonths; j++) {
                DriverMonthlyStats stats = monthlyStatsList.get(j);
                if (stats == null || stats.getStatisticsMonth() == null) {
                    windowPosCount = -1; // 标记为无效窗口
                    break;
                }

                Map<String, BigDecimal> counts = driverVehicleOrderMapper.sumPosAndCashCountByDriverIdAndMonth(
                        driverId, stats.getStatisticsMonth());
                if (counts != null && counts.get("posCount") != null) {
                    windowPosCount += counts.get("posCount").intValue();
                    windowCashCount += counts.get("cashCount") != null ? counts.get("cashCount").intValue() : 0;
                }
            }

            if (windowPosCount < 0) {
                continue; // 跳过无效窗口
            }

            int windowTotal = windowPosCount + windowCashCount;
            if (windowTotal > 0) {
                int windowAvgRatio = BigDecimal.valueOf(windowPosCount)
                        .divide(BigDecimal.valueOf(windowTotal), 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100))
                        .intValue();

                log.info("滑动窗口检查: driverId={}, startMonth={}, windowMonths={}, avgRatio={}, target={}",
                        driverId, monthlyStatsList.get(i).getStatisticsMonth(), requiredMonths, windowAvgRatio, targetValue);

                if (windowAvgRatio >= targetValue) {
                    maxConsecutive = requiredMonths;
                    break; // 找到连续达标的月份，完成成就
                }
            }
        }

        return maxConsecutive;
    }

    /**
     * 从description解析达标阈值
     * 例如："连续3月POS占比>=70%" -> 70
     */
    private int parseThresholdFromDescription(String description) {
        if (description == null || description.isEmpty()) {
            return 0;
        }
        // 匹配 >=数字% 或 >=数字 的模式
        Pattern pattern = Pattern.compile(">=(\\d+)");
        Matcher matcher = pattern.matcher(description);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return 0;
    }

    /**
     * 统计达标月份数（全年）- 使用POS次数计算
     */
    private int countQualifiedMonths(Long driverId, List<DriverMonthlyStats> monthlyStatsList, Integer targetValue) {
        if (monthlyStatsList.isEmpty() || targetValue == null) {
            log.info("countQualifiedMonths: monthlyStatsList为空或targetValue为null");
            return 0;
        }
        int count = 0;
        for (DriverMonthlyStats stats : monthlyStatsList) {
            int posRatio = calculatePosRatio(driverId, stats);
            log.info("达标月份检查: driverId={}, month={}, posRatio={}, targetValue={}",
                    driverId, stats.getStatisticsMonth(), posRatio, targetValue);
            if (posRatio >= targetValue) {
                count++;
            }
        }
        return count;
    }

    /**
     * 统计连续达标月数 - 使用POS次数计算
     */
    private int countConsecutiveQualifiedMonths(Long driverId, List<DriverMonthlyStats> monthlyStatsList, Integer targetValue) {
        if (monthlyStatsList.isEmpty() || targetValue == null) {
            log.info("countConsecutiveQualifiedMonths: monthlyStatsList为空或targetValue为null");
            return 0;
        }
        int count = 0;
        for (DriverMonthlyStats stats : monthlyStatsList) {
            int posRatio = calculatePosRatio(driverId, stats);
            log.info("连续达标月份检查: driverId={}, month={}, posRatio={}, targetValue={}",
                    driverId, stats.getStatisticsMonth(), posRatio, targetValue);
            if (posRatio >= targetValue) {
                count++;
            } else {
                break; // 连续中断
            }
        }
        return count;
    }

    /**
     * 计算单月POS次数占比 = POS次数 / (POS次数 + 现金次数) * 100
     * 使用缓存的数据
     */
    private int calculatePosRatio(Long driverId, DriverMonthlyStats stats) {
        if (stats == null || stats.getStatisticsMonth() == null) {
            log.info("calculatePosRatio: stats或statisticsMonth为null");
            return 0;
        }

        // 使用缓存的数据（已在getRecentMonthlyStats中查询）
        // monthlyPosAmount 实际存储 posCount，monthlyPowerSwapCount 实际存储 cashCount
        int posCount = stats.getMonthlyPosAmount() != null ? stats.getMonthlyPosAmount().intValue() : 0;
        int cashCount = stats.getMonthlyPowerSwapCount() != null ? stats.getMonthlyPowerSwapCount() : 0;

        log.info("calculatePosRatio: driverId={}, month={}, posCount={}, cashCount={}", driverId, stats.getStatisticsMonth(), posCount, cashCount);

        int total = posCount + cashCount;
        if (total <= 0) {
            log.info("calculatePosRatio: posCount + cashCount <= 0");
            return 0;
        }

        // 计算POS次数占比 = POS次数 / (POS次数 + 现金次数) * 100
        int ratio = BigDecimal.valueOf(posCount)
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .intValue();
        log.info("calculatePosRatio: driverId={}, month={}, posCount={}, cashCount={}, total={}, ratio={}",
                driverId, stats.getStatisticsMonth(), posCount, cashCount, total, ratio);
        return ratio;
    }

    /**
     * 根据成就类别获取当前值（累计数据）
     * 从订单表实时查询，不从累计表
     */
    private Integer getCurrentValueByCategory(Long driverId, DriverCumulativeData cumulativeData, Integer category) {
        if (driverId == null) {
            return 0;
        }

        switch (category) {
            case 1: // 换电站使用 - 累计换电次数
                // 从 vehicle_charge 表查询累计换电次数(type=2)
                Integer swapCount = vehicleChargeMapper.countTotalPowerSwapByDriverId(driverId);
                return swapCount != null ? swapCount : 0;

            case 2: // 换电忠诚 - 连续换电天数
                // 从 vehicle_charge 表查询最近365天的连续换电天数
                return calculateConsecutiveSwapDays(driverId);

            case 3: // 里程 - 累计里程
                // 从订单表查询累计里程
                BigDecimal mileage = driverVehicleOrderMapper.sumTotalMileageByDriverId(driverId);
                return mileage != null ? mileage.intValue() : 0;

            default:
                return 0;
        }
    }

    /**
     * 计算连续换电天数
     * 从 driver_rwb_daily 表查询所有历史换电记录，计算历史最长连续天数
     */
    private Integer calculateConsecutiveSwapDays(Long driverId) {
        if (driverId == null) {
            return 0;
        }

        try {
            // 获取最早有换电数据的日期
            LocalDate minDate = driverRwbDailyMapper.getMinCalculateDateByDriverId(driverId);
            if (minDate == null) {
                return 0;
            }

            // 获取最新日期
            LocalDate maxDate = driverRwbDailyMapper.getMaxCalculateDateByDriverId(driverId);
            if (maxDate == null) {
                return 0;
            }

            // 查询指定日期范围有换电的日期列表
            List<LocalDate> swapDates = driverRwbDailyMapper.findSwapDatesByDriverIdAndDateRange(
                    driverId, minDate, maxDate);

            if (swapDates == null || swapDates.isEmpty()) {
                return 0;
            }

            // 按日期排序，计算最长连续天数
            int maxConsecutive = 0;
            int currentConsecutive = 0;
            LocalDate prevDate = null;

            for (LocalDate date : swapDates) {
                if (prevDate == null) {
                    currentConsecutive = 1;
                } else if (date.equals(prevDate.plusDays(1))) {
                    // 连续日期
                    currentConsecutive++;
                } else {
                    // 中断
                    currentConsecutive = 1;
                }
                maxConsecutive = Math.max(maxConsecutive, currentConsecutive);
                prevDate = date;
            }

            log.info("计算连续换电天数: driverId={}, minDate={}, maxDate={}, maxConsecutive={}",
                    driverId, minDate, maxDate, maxConsecutive);
            return maxConsecutive;
        } catch (Exception e) {
            log.error("计算连续换电天数失败: driverId={}, error={}", driverId, e.getMessage());
            return 0;
        }
    }
}
