package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.common.common.dto.DriverQualityScoreMonthlyDTO;
import com.dr.driver.service.entity.DriverQualityScoreMonthly;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.entity.DriverVehicleOrder;
import com.dr.driver.service.entity.DriverVehicleOrderAlarmDetail;
import com.dr.driver.service.entity.DriverQualityScoreConfig;
import com.dr.driver.service.entity.DriverQualityCoefficientConfig;
import com.dr.driver.service.entity.DriverAlarmDeductionConfig;
import com.dr.driver.service.entity.DriverAttendanceScoreRule;
import com.dr.driver.service.calculator.QualityScoreCalculator.DimensionConfig;
import com.dr.driver.service.dto.MonthlyQualityScoreData;
import com.dr.driver.service.dto.MonthlyQualityScoreResult;
import com.dr.driver.service.mapper.DriverQualityScoreMonthlyMapper;
import com.dr.driver.service.mapper.VehicleChargeMapper;
import com.dr.driver.service.mapper.DriverVehicleOrderMapper;
import com.dr.driver.service.mapper.DriverVehicleOrderAlarmDetailMapper;
import com.dr.driver.service.mapper.DriverAttendanceScoreRuleMapper;
import com.dr.driver.common.common.constant.SysDictCodeConstant;
import com.dr.driver.service.service.DriverQualityScoreMonthlyService;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.DriverQualityScoreBonusConfigService;
import com.dr.driver.service.service.DriverQualityScoreConfigService;
import com.dr.driver.service.service.DriverAttendanceScoreRuleService;
import com.dr.driver.service.service.DriverQualityCoefficientConfigService;
import com.dr.driver.service.service.DriverAlarmDeductionConfigService;
import com.dr.driver.service.service.OrderService;
import com.dr.driver.service.service.SysDictService;
import com.dr.driver.service.service.VehicleChargeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 司机月度素质评分 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverQualityScoreMonthlyServiceImpl extends ServiceImpl<DriverQualityScoreMonthlyMapper, DriverQualityScoreMonthly> implements DriverQualityScoreMonthlyService {

    private final DriverQualityScoreMonthlyMapper qualityScoreMonthlyMapper;
    private final DriverUserService driverUserService;
    private final VehicleChargeMapper vehicleChargeMapper;
    private final DriverVehicleOrderMapper driverVehicleOrderMapper;
    private final DriverVehicleOrderAlarmDetailMapper driverVehicleOrderAlarmDetailMapper;
    private final DriverAttendanceScoreRuleMapper driverAttendanceScoreRuleMapper;
    private final DriverQualityScoreBonusConfigService bonusConfigService;
    private final DriverQualityScoreConfigService driverQualityScoreConfigService;
    private final DriverAttendanceScoreRuleService driverAttendanceScoreRuleService;
    private final DriverQualityCoefficientConfigService driverQualityCoefficientConfigService;
    private final DriverAlarmDeductionConfigService driverAlarmDeductionConfigService;
    private final OrderService orderService;
    private final VehicleChargeService vehicleChargeService;
    private final SysDictService sysDictService;

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyyMM");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean calculateAndSaveMonthlySummary(Long driverId, String scoreMonth) {
        // 1. 获取司机信息
        DriverUser driver = driverUserService.getById(driverId);
        if (driver == null) {
            log.error("司机不存在: {}", driverId);
            return false;
        }

        // 2. 解析月份，计算日期范围
        LocalDate monthStart = LocalDate.parse(scoreMonth + "01", DateTimeFormatter.ofPattern("yyyyMMdd"));
        LocalDate monthEnd = monthStart.plusMonths(1).minusDays(1);
        LocalDateTime startDateTime = monthStart.atStartOfDay();
        LocalDateTime endDateTime = monthEnd.atTime(LocalTime.MAX);

        // 3. 构建月度评分数据并计算
        MonthlyQualityScoreData scoreData = buildMonthlyQualityScoreData(driver, monthStart, monthEnd, startDateTime, endDateTime);
        MonthlyQualityScoreResult scoreResult = calculateMonthlyQualityScore(scoreData);

        // 4. 查询是否已存在记录
        DriverQualityScoreMonthly existing = qualityScoreMonthlyMapper.selectOne(
                new LambdaQueryWrapper<DriverQualityScoreMonthly>()
                        .eq(DriverQualityScoreMonthly::getDriverId, driverId)
                        .eq(DriverQualityScoreMonthly::getScoreMonth, scoreMonth)
        );

        LocalDateTime now = LocalDateTime.now();

        if (existing != null) {
            // 更新现有记录
            existing.setSafeDrivingScore(scoreResult.getSafeDrivingScore());
            existing.setSafeDrivingMileage((int) scoreData.getDailyMileage());
            existing.setCarEnvironmentScore(scoreResult.getCarEnvironmentScore());
            existing.setPowerStationScore(scoreResult.getPowerStationScore());
            existing.setAttendanceActivityScore(scoreResult.getAttendanceActivityScore());
            existing.setTotalScore(scoreResult.getTotalQualityScore().intValue());
            existing.setQualityCoefficient(scoreResult.getQualityCoefficient());
            existing.setAttendanceShifts(scoreData.getMonthlyShifts());
            existing.setSwapCount(scoreData.getBatterySwapCount());
            existing.setChargeCount(scoreData.getChargeCount());
            existing.setUpdateTime(now);
            qualityScoreMonthlyMapper.updateById(existing);
            log.info("更新司机 {} 月度质量评分成功，月份: {}", driverId, scoreMonth);
        } else {
            // 新增记录
            DriverQualityScoreMonthly monthly = new DriverQualityScoreMonthly();
            monthly.setDriverId(driverId);
            monthly.setScoreMonth(scoreMonth);
            monthly.setSafeDrivingScore(scoreResult.getSafeDrivingScore());
            monthly.setSafeDrivingMileage((int) scoreData.getDailyMileage());
            monthly.setCarEnvironmentScore(scoreResult.getCarEnvironmentScore());
            monthly.setPowerStationScore(scoreResult.getPowerStationScore());
            monthly.setAttendanceActivityScore(scoreResult.getAttendanceActivityScore());
            monthly.setTotalScore(scoreResult.getTotalQualityScore().intValue());
            monthly.setQualityCoefficient(scoreResult.getQualityCoefficient());
            monthly.setAttendanceShifts(scoreData.getMonthlyShifts());
            monthly.setSwapCount(scoreData.getBatterySwapCount());
            monthly.setChargeCount(scoreData.getChargeCount());
            monthly.setCreateTime(now);
            monthly.setUpdateTime(now);
            qualityScoreMonthlyMapper.insert(monthly);
            log.info("新增司机 {} 月度质量评分成功，月份: {}", driverId, scoreMonth);
        }

        return true;
    }

    @Override
    public DriverQualityScoreMonthly getScoreMonthlyList(Long driverId, String scoreMonth) {
        LambdaQueryWrapper<DriverQualityScoreMonthly> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(DriverQualityScoreMonthly::getDriverId, driverId);
        lambdaQueryWrapper.eq(DriverQualityScoreMonthly::getScoreMonth, scoreMonth);
        return this.getOne(lambdaQueryWrapper);
    }

    /**
     * 构建月度评分数据
     */
    private MonthlyQualityScoreData buildMonthlyQualityScoreData(DriverUser driver, LocalDate monthStart, LocalDate monthEnd,
                                                           LocalDateTime startDateTime, LocalDateTime endDateTime) {
        Long driverId = driver.getId();

        MonthlyQualityScoreData scoreData = new MonthlyQualityScoreData();

        // === 安全驾驶模块 ===
        // 1. 月度总里程
        long monthlyMileage = calculateMileageFromOrders(driverId, startDateTime, endDateTime);
        scoreData.setDailyMileage(monthlyMileage);

        // 2. 连续安全里程（取累计数据，暂为0）
        scoreData.setContinuousSafeMileage(0L);

        // 3. 从alarm表统计各类违规次数，计算扣分
        Map<String, Object> violationStats = calculateViolationFromAlarms(driverId, startDateTime, endDateTime);
        int violationCount = (int) violationStats.getOrDefault("violationCount", 0);
        int violationDeduction = (int) violationStats.getOrDefault("violationDeduction", 0);
        // 单月扣分上限30分
        if (violationDeduction > 30) {
            violationDeduction = 30;
        }
        scoreData.setViolationCount(violationCount);
        scoreData.setViolationDeduction(violationDeduction);

        // === 车厢环境模块 ===
        scoreData.setComplianceBonus(0);
        scoreData.setCarEnvironmentViolationDeduction(scoreData.getViolationDeduction());

        // === 换电站使用模块 ===
        // 1. 换电次数
        int batterySwapCount = vehicleChargeMapper.countPowerSwapByDriverIdAndTimeRange(driverId, startDateTime, endDateTime);
        scoreData.setBatterySwapCount(batterySwapCount);

        // 2. 充电次数
        int chargeCount = vehicleChargeMapper.countTotalChargingByDriverIdAndTimeRange(driverId, startDateTime, endDateTime);
        scoreData.setChargeCount(chargeCount);

        // 3. 是否纯换电（零充电）
        boolean zeroCharging = chargeCount == 0 && batterySwapCount > 0;
        scoreData.setZeroCharging(zeroCharging);

        // 4. 换电加分
        // 规则：swap >= 50 且 charge = 0 → 15分
        //      swap >= 50 且 charge > 0 → 5分
        //      swap >= 30 且 charge = 0 → 10分
        //      swap >= 30 且 charge > 0 → 5分
        //      swap > 0 且 charge = 0 → 5分 (保底)
        //      swap > 0 且 charge > 0 → 0分
        //      swap = 0 → 0分 (初始值)
        int powerStationBonus = 0;
        // 从字典读取配置
        int highThreshold = sysDictService.getDictValueInt(SysDictCodeConstant.POWER_STATION_THRESHOLD_HIGH, 50);
        int midThreshold = sysDictService.getDictValueInt(SysDictCodeConstant.POWER_STATION_THRESHOLD_MID, 30);
        int highBonus = sysDictService.getDictValueInt(SysDictCodeConstant.POWER_STATION_BONUS_HIGH, 15);
        int midBonus = sysDictService.getDictValueInt(SysDictCodeConstant.POWER_STATION_BONUS_MID, 10);
        int minBonus = sysDictService.getDictValueInt(SysDictCodeConstant.POWER_STATION_BONUS_MIN, 5);

        if (batterySwapCount >= highThreshold) {
            powerStationBonus = (chargeCount == 0) ? highBonus : minBonus;
        } else if (batterySwapCount >= midThreshold) {
            powerStationBonus = (chargeCount == 0) ? midBonus : minBonus;
        } else if (batterySwapCount > 0) {
            powerStationBonus = (chargeCount == 0) ? minBonus : 0;
        }
        scoreData.setPowerStationBonus(powerStationBonus);

        // === 出勤活跃度模块 ===
        // 1. 出勤天数（班数）
        int monthlyShifts = countWorkDays(driverId, startDateTime, endDateTime);
        scoreData.setMonthlyShifts(monthlyShifts);
        // 从字典读取全勤标准
        int fullAttendanceStandard = sysDictService.getDictValueInt(SysDictCodeConstant.FULL_ATTENDANCE_STANDARD, 24);
        scoreData.setFullAttendanceStandard(fullAttendanceStandard);

        // 2. 连续出勤天数（暂为0）
        scoreData.setContinuousAttendanceDays(0);

        // 3. 出勤加分
        int attendanceBonus = bonusConfigService.calculateBonusScore("出勤活跃度", monthlyShifts);
        scoreData.setAttendanceActivityScore(attendanceBonus);

        log.debug("司机 {} 月度评分数据构建完成 - 里程:{}, 换电:{}, 充电:{}, 出勤天数:{}, 违规次数:{}",
                driverId, monthlyMileage, batterySwapCount, chargeCount, monthlyShifts, violationCount);

        return scoreData;
    }

    /**
     * 计算月度质量评分（从数据库获取配置）
     */
    private MonthlyQualityScoreResult calculateMonthlyQualityScore(MonthlyQualityScoreData scoreData) {
        // 1. 加载配置
        Map<String, DimensionConfig> configs = loadActiveConfigs();
        List<DriverAttendanceScoreRule> attendanceRules = driverAttendanceScoreRuleService.getActiveRules();

        // 2. 安全驾驶：基础分 + 无违规里程加分 - 违规扣分
        // 无违规里程 = 总里程 - 有违规的里程
        // 每100km加1分，无上限，但总分最多100分
        int safeBaseScore = configs.get("安全驾驶") != null ? configs.get("安全驾驶").getBaseScore() : 80;
        long safeMileageNoViolation = scoreData.getDailyMileage() - scoreData.getViolationMileage();
        if (safeMileageNoViolation < 0) safeMileageNoViolation = 0;
        int safeBonus = (int) (safeMileageNoViolation / 100L);
        int safeDrivingScore = safeBaseScore + safeBonus - scoreData.getViolationDeduction();
        safeDrivingScore = Math.max(Math.min(safeDrivingScore, 100), 0);

        // 3. 车厢环境：基础分 - 扣分
        int carEnvBaseScore = configs.get("车厢环境") != null ? configs.get("车厢环境").getBaseScore() : 0;
        int carEnvironmentScore = carEnvBaseScore - scoreData.getCarEnvironmentViolationDeduction();
        carEnvironmentScore = Math.max(Math.min(carEnvironmentScore, 100), 0);

        // 4. 换电站使用：基础分 + 加分
        int powerBaseScore = configs.get("换电站使用") != null ? configs.get("换电站使用").getBaseScore() : 0;
        int powerStationScore = powerBaseScore + scoreData.getPowerStationBonus();
        powerStationScore = Math.max(Math.min(powerStationScore, 100), 0);

        // 5. 出勤活跃度：按班数计算基础分 + 加分
        int attendanceBaseScore = calculateAttendanceBaseScore(scoreData.getMonthlyShifts(), attendanceRules);
        int attendanceActivityScore = attendanceBaseScore + scoreData.getAttendanceActivityScore();
        attendanceActivityScore = Math.max(Math.min(attendanceActivityScore, 100), 0);

        // 6. 计算总分（加权平均）
        BigDecimal safeWeight = configs.get("安全驾驶") != null ? configs.get("安全驾驶").getWeight() : new BigDecimal("0.40");
        BigDecimal carEnvWeight = configs.get("车厢环境") != null ? configs.get("车厢环境").getWeight() : new BigDecimal("0.25");
        BigDecimal powerWeight = configs.get("换电站使用") != null ? configs.get("换电站使用").getWeight() : new BigDecimal("0.25");
        BigDecimal attendanceWeight = configs.get("出勤活跃度") != null ? configs.get("出勤活跃度").getWeight() : new BigDecimal("0.10");

        // 7. 计算总评分和质素系数（先乘后加）
        BigDecimal totalScore = BigDecimal.valueOf(safeDrivingScore).multiply(safeWeight)
                .add(BigDecimal.valueOf(carEnvironmentScore).multiply(carEnvWeight))
                .add(BigDecimal.valueOf(powerStationScore).multiply(powerWeight))
                .add(BigDecimal.valueOf(attendanceActivityScore).multiply(attendanceWeight));

        // 从数据库获取质素系数
        DriverQualityCoefficientConfig coefficientConfig = driverQualityCoefficientConfigService.getByScore(totalScore);
        BigDecimal qualityCoefficient = coefficientConfig != null ? coefficientConfig.getCoefficient() : BigDecimal.ONE;

        return new MonthlyQualityScoreResult(
                safeDrivingScore, carEnvironmentScore, powerStationScore, attendanceActivityScore,
                totalScore, qualityCoefficient);
    }

    /**
     * 加载生效的配置
     */
    private Map<String, DimensionConfig> loadActiveConfigs() {
        QueryWrapper<DriverQualityScoreConfig> wrapper = new QueryWrapper<>();
        wrapper.eq("is_active", 1);
        wrapper.and(w -> w.isNull("effective_start_time")
                .or().le("effective_start_time", LocalDateTime.now()));
        wrapper.and(w -> w.isNull("effective_end_time")
                .or().ge("effective_end_time", LocalDateTime.now()));

        List<DriverQualityScoreConfig> configs = driverQualityScoreConfigService.list(wrapper);

        if (configs == null || configs.isEmpty()) {
            log.warn("未找到生效的质素评分配置，使用默认配置");
            return getDefaultConfigs();
        }

        return extractDimensionConfigs(configs);
    }

    /**
     * 提取维度配置
     */
    private Map<String, DimensionConfig> extractDimensionConfigs(List<DriverQualityScoreConfig> configs) {
        Map<String, DimensionConfig> result = new HashMap<>();
        for (DriverQualityScoreConfig config : configs) {
            DimensionConfig dimConfig = new DimensionConfig();
            dimConfig.setBaseScore(config.getBaseScore() != null ? config.getBaseScore().intValue() : 80);
            dimConfig.setWeight(config.getDimensionWeight() != null ? config.getDimensionWeight() : new BigDecimal("0.25"));
            result.put(config.getDimensionName(), dimConfig);
        }
        return result;
    }

    /**
     * 获取默认配置
     */
    private Map<String, DimensionConfig> getDefaultConfigs() {
        Map<String, DimensionConfig> defaultConfigs = new HashMap<>();

        DimensionConfig safeDrivingConfig = new DimensionConfig();
        safeDrivingConfig.setBaseScore(80);
        safeDrivingConfig.setWeight(new BigDecimal("0.40"));
        defaultConfigs.put("安全驾驶", safeDrivingConfig);

        DimensionConfig carEnvironmentConfig = new DimensionConfig();
        carEnvironmentConfig.setBaseScore(80);
        carEnvironmentConfig.setWeight(new BigDecimal("0.25"));
        defaultConfigs.put("车厢环境", carEnvironmentConfig);

        DimensionConfig powerStationConfig = new DimensionConfig();
        powerStationConfig.setBaseScore(80);
        powerStationConfig.setWeight(new BigDecimal("0.25"));
        defaultConfigs.put("换电站使用", powerStationConfig);

        DimensionConfig attendanceConfig = new DimensionConfig();
        attendanceConfig.setBaseScore(70);
        attendanceConfig.setWeight(new BigDecimal("0.10"));
        defaultConfigs.put("出勤活跃度", attendanceConfig);

        return defaultConfigs;
    }

    /**
     * 根据出勤班数和规则计算基础分
     */
    private int calculateAttendanceBaseScore(int monthlyShifts, List<DriverAttendanceScoreRule> rules) {
        if (rules == null || rules.isEmpty()) {
            // 默认规则
            if (monthlyShifts >= 24) return 100;
            else if (monthlyShifts >= 22) return 95;
            else if (monthlyShifts >= 18) return 90;
            else if (monthlyShifts >= 15) return 85;
            else if (monthlyShifts >= 12) return 80;
            else if (monthlyShifts >= 8) return 70;
            else if (monthlyShifts >= 4) return 55;
            else return 40;
        }

        // 按规则匹配（按priority排序）
        for (DriverAttendanceScoreRule rule : rules) {
            Integer minShifts = rule.getMinShifts();
            Integer maxShifts = rule.getMaxShifts();

            if (minShifts != null && maxShifts != null) {
                // 有范围的情况: min <= shifts <= max
                if (monthlyShifts >= minShifts && monthlyShifts <= maxShifts) {
                    return rule.getScore() != null ? rule.getScore() : 70;
                }
            } else if (minShifts != null) {
                // 无上限的情况: min <= shifts (如 24+)
                if (monthlyShifts >= minShifts) {
                    return rule.getScore() != null ? rule.getScore() : 70;
                }
            } else if (maxShifts != null) {
                // 无下限的情况: shifts <= max
                if (monthlyShifts <= maxShifts) {
                    return rule.getScore() != null ? rule.getScore() : 70;
                }
            }
        }
        return 40;
    }

    /**
     * 从订单表计算指定月份的行驶里程
     * 只统计driving_mileage > 0的订单
     */
    private long calculateMileageFromOrders(Long driverId, LocalDateTime monthStart, LocalDateTime monthEnd) {
        List<DriverVehicleOrder> orders = orderService.lambdaQuery()
                .eq(DriverVehicleOrder::getDriverId, driverId)
                .ge(DriverVehicleOrder::getActualPickupTime, monthStart)
                .le(DriverVehicleOrder::getActualPickupTime, monthEnd)
                .list();

        if (orders == null || orders.isEmpty()) {
            return 0L;
        }

        long totalMileage = 0L;
        for (DriverVehicleOrder order : orders) {
            if (order.getDrivingMileage() != null && order.getDrivingMileage().compareTo(BigDecimal.ZERO) > 0) {
                totalMileage += order.getDrivingMileage().longValue();
            }
        }
        return totalMileage;
    }

    /**
     * 从alarm表统计各类违规次数，计算扣分
     * 从配置表driver_alarm_deduction_config获取扣分配置
     */
    private Map<String, Object> calculateViolationFromAlarms(Long driverId, LocalDateTime monthStart, LocalDateTime monthEnd) {
        // 按类型统计报警次数
        List<Map<String, Object>> alarmCounts = driverVehicleOrderAlarmDetailMapper.selectAlarmCountByDriverAndDateRange(
                driverId, monthStart, monthEnd);

        Map<String, Object> result = new HashMap<>();
        if (alarmCounts == null || alarmCounts.isEmpty()) {
            result.put("violationCount", 0);
            result.put("violationDeduction", 0);
            return result;
        }

        // 获取所有启用的扣分配置
        Map<Integer, DriverAlarmDeductionConfig> configMap = driverAlarmDeductionConfigService.getActiveConfigs().stream()
                .collect(Collectors.toMap(
                        c -> Integer.parseInt(c.getAlarmType()),
                        c -> c,
                        (a, b) -> a
                ));

        int totalCount = 0;
        int totalDeduction = 0;

        for (Map<String, Object> alarm : alarmCounts) {
            Integer alarmType = (Integer) alarm.get("alarmType");
            Integer count = ((Number) alarm.get("alarmCount")).intValue();
            if (alarmType == null || count == null || count == 0) continue;

            DriverAlarmDeductionConfig config = configMap.get(alarmType);
            if (config == null) continue;

            totalCount += count;

            // 计算扣分：扣分值 × 次数（不超过最大次数限制）
            int maxCount = config.getMaxDeductionCount() != null ? config.getMaxDeductionCount() : 0;
            int actualCount = (maxCount > 0) ? Math.min(count, maxCount) : count;
            totalDeduction += config.getDeductionScore() * actualCount;
        }

        result.put("violationCount", totalCount);
        result.put("violationDeduction", totalDeduction);
        return result;
    }

    /**
     * 统计司机指定月份的出勤天数
     * 按actual_return_time查询并按天去重，一天只算一次出勤
     * 只统计driving_mileage > 0的订单
     */
    private int countWorkDays(Long driverId, LocalDateTime monthStart, LocalDateTime monthEnd) {
        List<DriverVehicleOrder> orders = orderService.lambdaQuery()
                .eq(DriverVehicleOrder::getDriverId, driverId)
                .isNotNull(DriverVehicleOrder::getActualReturnTime)
                .ge(DriverVehicleOrder::getActualReturnTime, monthStart)
                .le(DriverVehicleOrder::getActualReturnTime, monthEnd)
                .gt(DriverVehicleOrder::getDrivingMileage, BigDecimal.ZERO)
                .list();

        if (orders == null || orders.isEmpty()) {
            return 0;
        }

        // 按实际还车日期去重（一天只算一次出勤）
        return orders.stream()
                .map(o -> o.getActualReturnTime().toLocalDate())
                .collect(java.util.stream.Collectors.toSet())
                .size();
    }

    /**
     * 获取司机指定时间段的抽烟报警次数
     */
    private int getSmokeAlarmCountForDate(Long driverId, LocalDateTime startTime, LocalDateTime endTime) {
        Integer count = driverVehicleOrderAlarmDetailMapper.countSmokeAlarmByDriverAndDate(driverId, startTime, endTime);
        return count != null ? count : 0;
    }

    @Override
    public BigDecimal calculateAverageMonthlyQualityScore(Long driverId) {
        if (driverId == null) {
            return BigDecimal.ZERO;
        }

        // 获取所有月度评分记录
        List<DriverQualityScoreMonthly> monthlyList = lambdaQuery()
                .eq(DriverQualityScoreMonthly::getDriverId, driverId)
                .isNotNull(DriverQualityScoreMonthly::getTotalScore)
                .gt(DriverQualityScoreMonthly::getTotalScore, 0)
                .list();

        if (monthlyList == null || monthlyList.isEmpty()) {
            return BigDecimal.ZERO;
        }

        // 计算所有月度总分的平均值
        double sum = monthlyList.stream()
                .mapToInt(DriverQualityScoreMonthly::getTotalScore)
                .sum();
        double avg = sum / monthlyList.size();

        return BigDecimal.valueOf(avg).setScale(2, BigDecimal.ROUND_HALF_UP);
    }

    @Override
    public Page<DriverQualityScoreMonthlyDTO> selectPageWithDriver(Page<DriverQualityScoreMonthlyDTO> page, String scoreMonth, String driverName) {
        return qualityScoreMonthlyMapper.selectPageWithDriver(page, scoreMonth, driverName);
    }
}