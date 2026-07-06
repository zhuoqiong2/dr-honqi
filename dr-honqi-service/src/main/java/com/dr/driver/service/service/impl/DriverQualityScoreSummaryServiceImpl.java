package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.dto.QualityScoreData;
import com.dr.driver.service.dto.QualityScoreResult;
import com.dr.driver.service.entity.*;
import com.dr.driver.service.mapper.DriverQualityScoreSummaryMapper;
import com.dr.driver.service.mapper.DriverQualityScoreMonthlyMapper;
import com.dr.driver.service.mapper.DriverRwbDailyMapper;
import com.dr.driver.service.mapper.DriverVehicleOrderAlarmDetailMapper;
import com.dr.driver.service.mapper.VehicleChargeMapper;
import com.dr.driver.common.common.constant.SysDictCodeConstant;
import com.dr.driver.service.service.DriverQualityScoreSummaryService;
import com.dr.driver.service.service.DriverQualityScoreBonusConfigService;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.DriverMonthlyStatsService;
import com.dr.driver.service.service.DriverCumulativeDataService;
import com.dr.driver.service.service.OrderService;
import com.dr.driver.service.service.DriverVehicleOrderEventDetailService;
import com.dr.driver.service.service.QualityScoreService;
import com.dr.driver.service.service.SysDictService;
import com.dr.driver.service.service.VehicleChargeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 素质评分综合表服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverQualityScoreSummaryServiceImpl extends ServiceImpl<DriverQualityScoreSummaryMapper, DriverQualityScoreSummary> implements DriverQualityScoreSummaryService {

    private final DriverQualityScoreSummaryMapper driverQualityScoreSummaryMapper;
    private final DriverQualityScoreMonthlyMapper qualityScoreMonthlyMapper;
    private final DriverUserService driverUserService;
    private final QualityScoreService qualityScoreService;
    private final DriverQualityScoreBonusConfigService bonusConfigService;
    private final OrderService orderService;
    private final DriverVehicleOrderEventDetailService driverVehicleOrderEventDetailService;
    private final VehicleChargeService vehicleChargeService;
    private final VehicleChargeMapper vehicleChargeMapper;
    private final DriverVehicleOrderAlarmDetailMapper alarmDetailMapper;
    private final DriverMonthlyStatsService driverMonthlyStatsService;
    private final DriverCumulativeDataService driverCumulativeDataService;
    private final DriverRwbDailyMapper driverRwbDailyMapper;
    private final SysDictService sysDictService;

    @Override
    public DriverQualityScoreSummary getByDriverIdAndDate(Long driverId, String calculateDate) {
        return this.lambdaQuery()
                .eq(DriverQualityScoreSummary::getDriverId, driverId)
                .eq(DriverQualityScoreSummary::getCalculateDate, calculateDate)
                .one();
    }

    @Override
    public List<DriverQualityScoreSummary> listByDriverId(Long driverId) {
        QueryWrapper<DriverQualityScoreSummary> wrapper = new QueryWrapper<>();
        wrapper.eq("driver_id", driverId);
        wrapper.orderByDesc("calculate_date");
        return driverQualityScoreSummaryMapper.selectList(wrapper);
    }

    @Override
    public IPage<DriverQualityScoreSummary> pageByDate(Page<DriverQualityScoreSummary> page, String calculateDate, String driverName) {
        QueryWrapper<DriverQualityScoreSummary> wrapper = new QueryWrapper<>();
        if (calculateDate != null && !calculateDate.isEmpty()) {
            wrapper.eq("calculate_date", calculateDate);
        }
        if (driverName != null && !driverName.isEmpty()) {
            wrapper.like("driver_name", driverName);
        }
        wrapper.orderByDesc("calculate_date", "total_quality_score");
        return driverQualityScoreSummaryMapper.selectPage(page, wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean calculateAndUpdateDailySummary(Long driverId, String calculateDate) {
        // 1. 获取司机信息
        DriverUser driver = driverUserService.getById(driverId);
        if (driver == null) {
            log.warn("司机 {} 不存在，跳过", driverId);
            return false;
        }

        // 2. 构建评分数据 & 计算结果
        QualityScoreData scoreData = buildDailyQualityScoreData(driver, calculateDate);
        QualityScoreResult scoreResult = qualityScoreService.calculateQualityScore(scoreData, driverId);
        if (scoreResult == null || scoreResult.getTotalQualityScore() == null) {
            log.warn("司机 {} 在 {} 评分结果为空，scoreResult: {}, totalScore: {}",
                driverId, calculateDate, scoreResult,
                scoreResult != null ? scoreResult.getTotalQualityScore() : "null");
            return false;
        }

        // 3. 获取昨日评分（用于计算趋势）
        LocalDate yesterday = LocalDate.parse(calculateDate).minusDays(1);
        DriverQualityScoreSummary yesterdaySummary = getByDriverIdAndDate(driverId, yesterday.toString());
        BigDecimal yesterdayScore = yesterdaySummary != null ? yesterdaySummary.getTotalQualityScore() : null;

        // 4. 计算趋势
        String scoreTrend = calculateTrend(yesterdayScore, scoreResult.getTotalQualityScore());

        // 5. 查询是否已存在记录（用于处理并发）
        DriverQualityScoreSummary existing = getByDriverIdAndDate(driverId, calculateDate);

        // 6. 构建实体对象
        DriverQualityScoreSummary summary;
        if (existing != null) {
            summary = existing;
        } else {
            summary = new DriverQualityScoreSummary();
            summary.setDriverId(driverId);
            summary.setCalculateDate(calculateDate);
        }

        // 7. 填充属性
        summary.setDriverName(driver.getUsername());
        summary.setDriverPhone(driver.getPhone() != null ? driver.getPhone() : "");
        summary.setScoreMonth(LocalDate.parse(calculateDate).format(DateTimeFormatter.ofPattern("yyyyMM")));
        summary.setSafeDrivingScore(scoreResult.getSafeDrivingScore());
        summary.setCarEnvironmentScore(scoreResult.getCarEnvironmentScore());
        summary.setPowerStationScore(scoreResult.getPowerStationScore());
        summary.setAttendanceActivityScore(scoreResult.getAttendanceActivityScore());
        summary.setTotalQualityScore(scoreResult.getTotalQualityScore());
        summary.setQualityCoefficient(scoreResult.getQualityCoefficient());
        summary.setScoreTrend(scoreTrend);
        summary.setLastDayScore(yesterdayScore);
        summary.setAttendanceShifts(scoreData.getMonthlyShifts());

        // 8. 执行保存 - 使用原子操作避免Deadlock
        summary.setCreateTime(LocalDateTime.now());
        summary.setUpdateTime(LocalDateTime.now());
        int affected = baseMapper.atomicSaveOrUpdate(summary);
        boolean success = affected > 0;

        if (success) {
            log.info("司机 {} 评分计算成功，日期：{}，总分：{}", driverId, calculateDate, scoreResult.getTotalQualityScore());
        }
        return success;
    }

    // --- 辅助方法补充 (请确保这些方法在你的 Service 中存在且优化过) ---

    /**
     * 获取当天参与排名的总人数
     * 必须使用 selectCount，不能 selectList
     */
    private long getTotalRankDriversCount(String calculateDate) {
        return this.baseMapper.selectCount(new LambdaQueryWrapper<DriverQualityScoreSummary>()
                .eq(DriverQualityScoreSummary::getCalculateDate, calculateDate));
    }

    /**
     * 返回包含排名和总人数的 Map
     */
    private Map<String, Object> calculateRankByDate(String calculateDate, BigDecimal currentScore) {
        Map<String, Object> result = new HashMap<>();

        if (currentScore == null) {
            result.put("rank", 0);
            result.put("totalCount", 0L);
            return result;
        }

        // 1. 统计当天总人数
        QueryWrapper<DriverQualityScoreSummary> totalWrapper = new QueryWrapper<>();
        totalWrapper.eq("calculate_date", calculateDate);
        Long totalCount = this.baseMapper.selectCount(totalWrapper);

        if (totalCount == 0) {
            result.put("rank", 1);
            result.put("totalCount", 0L);
            return result;
        }

        // 2. 统计分数比我高的人数
        QueryWrapper<DriverQualityScoreSummary> betterWrapper = new QueryWrapper<>();
        betterWrapper.eq("calculate_date", calculateDate);
        betterWrapper.gt("total_quality_score", currentScore);
        Integer countBetter = Math.toIntExact(this.baseMapper.selectCount(betterWrapper));

        // 3. 放入 Map
        result.put("rank", countBetter + 1);
        result.put("totalCount", totalCount);

        return result;
    }

    /**
     * 从各数据源构建日评分数据
     * 核心逻辑：
     * 1. 安全驾驶：取当日实时数据
     * 2. 月度数据（换电/出勤）：优先取上个月driver_quality_score_monthly数据
     *    如果有上月数据，各项基础分按上月评分计算
     *    如果没有上月数据，按driver_quality_score_config表配置计算
     */
    private QualityScoreData buildDailyQualityScoreData(DriverUser driver, String calculateDate) {
        Long driverId = driver.getId();
        LocalDate calcDate = LocalDate.parse(calculateDate);
        LocalDateTime dayStart = calcDate.atStartOfDay();
        LocalDateTime dayEnd = calcDate.atTime(LocalTime.MAX);

        // 计算上个月年月（用于获取上月的月度评分数据）
        String lastMonthStr = calcDate.minusMonths(1).format(DateTimeFormatter.ofPattern("yyyyMM"));

        try {
            // 1. 预加载所有依赖数据（避免散落在逻辑中）
            // 1.1 累计数据（含连续出勤）
            DriverCumulativeData cumulativeData = driverCumulativeDataService.getByDriverId(driverId);
            // 1.2 上月统计数据（核心：判断是否已结算）
            DriverMonthlyStats lastMonthStats = driverMonthlyStatsService.getByDriverIdAndMonth(driverId, lastMonthStr);
            // 1.3 上月素质评分数据（如果有就用上月评分作为基础分）
            DriverQualityScoreMonthly lastMonthQualityScore = qualityScoreMonthlyMapper.selectOne(
                    new LambdaQueryWrapper<DriverQualityScoreMonthly>()
                            .eq(DriverQualityScoreMonthly::getDriverId, driverId)
                            .eq(DriverQualityScoreMonthly::getScoreMonth, lastMonthStr)
            );
            boolean hasLastMonthQualityScore = lastMonthQualityScore != null;

            // 1.4 当日订单数据（用于判断是否出勤）
            List<Long> orderIds = getOrderIdsForDate(driverId, dayStart, dayEnd);
            boolean hasOrderToday = orderIds != null && !orderIds.isEmpty();

            // 2. 构建结果对象
            QualityScoreData scoreData = new QualityScoreData();

            // --- 安全驾驶模块 ---
            // 直接从订单表计算当日里程
            long dailyMileage = calculateMileageFromOrders(driverId, dayStart, dayEnd);
            long continuousSafeMileage = 0L; // 暂无连续安全里程数据

            scoreData.setDailyMileage(dailyMileage);
            scoreData.setContinuousSafeMileage(continuousSafeMileage);
            scoreData.setViolationDeduction(0); // 暂无违章数据

            // --- 车厢环境模块 ---
            int smokeCount = getSmokeAlarmCountForDate(driverId, dayStart, dayEnd);
            scoreData.setCarEnvironmentViolationDeduction(smokeCount * 10);
            scoreData.setComplianceBonus(0);

            // --- 月度数据通用判断逻辑 ---
            // 判断上个月素质评分是否存在
            boolean hasLastMonthData = (lastMonthStats != null);
            boolean isLastMonthConverted = hasLastMonthData && lastMonthStats.getIsConverted() != null && lastMonthStats.getIsConverted() == 1;

            // --- 换电站使用模块 ---
            // 如果有上月素质评分，用上月评分作为基础分
            int monthlyPowerSwapCount = 0;
            int monthlyChargeCount = 0;
            int basePowerStationScore = 80; // 默认基础分
            if (hasLastMonthQualityScore) {
                basePowerStationScore = lastMonthQualityScore.getPowerStationScore() != null ? lastMonthQualityScore.getPowerStationScore() : 80;
                // 用上月的换电次数和充电次数
                if (lastMonthQualityScore.getSwapCount() != null) {
                    monthlyPowerSwapCount = lastMonthQualityScore.getSwapCount();
                }
                if (lastMonthQualityScore.getChargeCount() != null) {
                    monthlyChargeCount = lastMonthQualityScore.getChargeCount();
                }
            } else if (hasLastMonthData && lastMonthStats.getMonthlyPowerSwapCount() != null) {
                monthlyPowerSwapCount = lastMonthStats.getMonthlyPowerSwapCount();
            }
            scoreData.setBatterySwapCount(monthlyPowerSwapCount);
            scoreData.setZeroCharging(monthlyChargeCount == 0 && monthlyPowerSwapCount > 0);

            // 换电加分：仅月度计算时使用，每日维度不计算加分项
            int powerStationBonus = 0;
            scoreData.setPowerStationBonus(powerStationBonus);
            // 设置基础分供QualityScoreService使用
            scoreData.setBasePowerStationScore(basePowerStationScore);

            // --- 出勤活跃度模块 ---
            // 如果有上月素质评分，用上月评分作为基础分
            int monthlyWorkDays = -1;
            int baseAttendanceScore = 70; // 默认基础分
            if (hasLastMonthQualityScore) {
                baseAttendanceScore = lastMonthQualityScore.getAttendanceActivityScore() != null ? lastMonthQualityScore.getAttendanceActivityScore() : 70;
                // 用上月的出勤天数
                if (lastMonthQualityScore.getAttendanceShifts() != null) {
                    monthlyWorkDays = lastMonthQualityScore.getAttendanceShifts();
                }
            } else if (hasLastMonthData && lastMonthStats.getMonthlyWorkDays() != null) {
                monthlyWorkDays = lastMonthStats.getMonthlyWorkDays();
            }
            scoreData.setMonthlyShifts(monthlyWorkDays);

            // 连续出勤天数：只有上月已结算才从累计表获取，否则0
            int continuousAttendanceDays = 0;
            if (isLastMonthConverted && cumulativeData != null && cumulativeData.getConsecutiveWorkDays() != null) {
                continuousAttendanceDays = cumulativeData.getConsecutiveWorkDays();
            }
            scoreData.setContinuousAttendanceDays(continuousAttendanceDays);
            // 从字典读取全勤标准
            int fullAttendanceStandard = sysDictService.getDictValueInt(SysDictCodeConstant.FULL_ATTENDANCE_STANDARD, 24);
            scoreData.setFullAttendanceStandard(fullAttendanceStandard);

            // 出勤加分：按配置计算bonus
            int attendanceBonus = bonusConfigService.calculateBonusScore("出勤活跃度", continuousAttendanceDays);
            scoreData.setAttendanceActivityScore(attendanceBonus);
            // 设置基础分供QualityScoreService使用
            scoreData.setBaseAttendanceScore(baseAttendanceScore);

            // --- 安全驾驶基础分：固定80分，不从上月月度表继承 ---
            int baseSafeDrivingScore = 80;
            scoreData.setBaseSafeDrivingScore(baseSafeDrivingScore);

            // --- 车厢环境基础分：固定80分，不从上月月度表继承 ---
            int baseCarEnvironmentScore = 80;
            scoreData.setBaseCarEnvironmentScore(baseCarEnvironmentScore);

            log.debug("司机 {} 日期 {} 评分数据构建完成 - 里程:{}, 抽烟:{}, 换电:{}, 出勤:{}, 连续出勤:{}, 今日订单:{}, 上月素质评分:{}, 安全基础分:{}, 环境基础分:{}, 换电基础分:{}, 出勤基础分:{}",
                    driverId, calculateDate, dailyMileage, smokeCount, powerStationBonus, monthlyWorkDays, continuousAttendanceDays, hasOrderToday,
                    hasLastMonthQualityScore, baseSafeDrivingScore, baseCarEnvironmentScore, basePowerStationScore, baseAttendanceScore);

            return scoreData;

        } catch (Exception e) {
            log.error("构建司机 {} 日期 {} 评分数据失败", driverId, calculateDate, e);
            throw new RuntimeException("构建评分数据失败: " + e.getMessage(), e);
        }
    }

    /**
     * 获取司机指定日期的订单ID列表
     */
    private List<Long> getOrderIdsForDate(Long driverId, LocalDateTime dayStart, LocalDateTime dayEnd) {
        List<DriverVehicleOrder> orders = orderService.lambdaQuery()
                .eq(DriverVehicleOrder::getDriverId, driverId)
                .ge(DriverVehicleOrder::getActualPickupTime, dayStart)
                .le(DriverVehicleOrder::getActualPickupTime, dayEnd)
                .list();
        return orders.stream()
                .map(DriverVehicleOrder::getId)
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * 获取司机指定日期的换电次数
     */
    private int getBatterySwapCountForDate(Long driverId, LocalDateTime dayStart, LocalDateTime dayEnd) {
        // 通过子查询关联订单表，直接获取换电记录次数
        Integer count = vehicleChargeMapper.countByDriverIdAndTimeRange(driverId, dayStart, dayEnd);
        return count != null ? count : 0;
    }

    /**
     * 统计司机指定月份的出勤天数（去重统计订单日期）
     */
    private int countOrdersByMonth(Long driverId, LocalDateTime monthStart, LocalDateTime monthEnd) {
        // 获取该月所有订单，按日期去重
        List<DriverVehicleOrder> orders = orderService.lambdaQuery()
                .eq(DriverVehicleOrder::getDriverId, driverId)
                .ge(DriverVehicleOrder::getActualPickupTime, monthStart)
                .le(DriverVehicleOrder::getActualPickupTime, monthEnd)
                .orderByAsc(DriverVehicleOrder::getActualPickupTime)
                .list();

        if (orders == null || orders.isEmpty()) {
            return 0;
        }

        // 按日期去重
        java.util.Set<LocalDate> orderDates = orders.stream()
                .map(o -> o.getActualPickupTime().toLocalDate())
                .collect(java.util.stream.Collectors.toSet());

        return orderDates.size();
    }

    /**
     * 从driver_vehicle_order_event_detail表计算指定日期的行驶里程（包含截断和非截断）
     */
    private long calculateMileageFromOrders(Long driverId, LocalDateTime dayStart, LocalDateTime dayEnd) {
        LocalDate date = dayStart.toLocalDate();

        // 从driver_vehicle_order_event_detail表查询当天的分割记录（包含截断，用于里程计算）
        List<com.dr.driver.service.entity.DriverVehicleOrderEventDetail> splits = driverVehicleOrderEventDetailService.lambdaQuery()
                .eq(com.dr.driver.service.entity.DriverVehicleOrderEventDetail::getDriverId, driverId)
                .eq(com.dr.driver.service.entity.DriverVehicleOrderEventDetail::getSplitDate, date)
                .list();

        if (splits == null || splits.isEmpty()) {
            return 0L;
        }

        long totalMileage = 0L;
        for (com.dr.driver.service.entity.DriverVehicleOrderEventDetail split : splits) {
            if (split.getSplitMileage() != null) {
                totalMileage += split.getSplitMileage().longValue();
            }
        }
        return totalMileage;
    }

    /**
     * 获取司机指定日期的抽烟报警次数（每次扣10分，文档标准）
     */
    private int getSmokeAlarmCountForDate(Long driverId, LocalDateTime dayStart, LocalDateTime dayEnd) {
        Integer count = alarmDetailMapper.countSmokeAlarmByDriverAndDate(driverId, dayStart, dayEnd);
        return count != null ? count : 0;
    }

    /**
     * 计算趋势
     */
    private String calculateTrend(BigDecimal lastScore, BigDecimal currentScore) {
        if (lastScore == null) {
            return null;
        }
        if (currentScore == null) {
            return null;
        }
        if (currentScore.compareTo(lastScore) > 0) {
            return "上升";
        } else if (currentScore.compareTo(lastScore) < 0) {
            return "下降";
        } else {
            return "持平";
        }
    }

    @Override
    public int getHistoryScoreCount(Long driverId) {
        if (driverId == null) {
            return 0;
        }
        QueryWrapper<DriverQualityScoreSummary> wrapper = new QueryWrapper<>();
        wrapper.eq("driver_id", driverId);
        return Math.toIntExact(count(wrapper));
    }

    @Override
    public BigDecimal calculateAverageTotalQualityScore(Long driverId) {
        if (driverId == null) {
            return BigDecimal.ZERO;
        }
        QueryWrapper<DriverQualityScoreSummary> wrapper = new QueryWrapper<>();
        wrapper.eq("driver_id", driverId);
        wrapper.isNotNull("total_quality_score");
        wrapper.gt("total_quality_score", 0);

        // 获取所有历史评分记录
        List<DriverQualityScoreSummary> summaries = list(wrapper);

        if (summaries == null || summaries.isEmpty()) {
            return BigDecimal.ZERO;
        }

        // 过滤掉当天数据，只计算历史平均分（按天计算）
        String today = LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        final String finalToday = today;
        summaries = summaries.stream()
                .filter(s -> s.getCalculateDate() == null || !s.getCalculateDate().equals(finalToday))
                .collect(Collectors.toList());

        if (summaries.isEmpty()) {
            return BigDecimal.ZERO;
        }

        // 计算总分
        BigDecimal totalScore = BigDecimal.ZERO;
        for (DriverQualityScoreSummary summary : summaries) {
            if (summary.getTotalQualityScore() != null) {
                totalScore = totalScore.add(summary.getTotalQualityScore());
            }
        }

        // 计算平均值 = 总分 / 记录数
        return totalScore.divide(BigDecimal.valueOf(summaries.size()), 2, BigDecimal.ROUND_HALF_UP);
    }

}
