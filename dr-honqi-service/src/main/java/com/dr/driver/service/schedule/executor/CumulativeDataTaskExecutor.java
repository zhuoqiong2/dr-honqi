package com.dr.driver.service.schedule.executor;

import com.dr.driver.service.entity.DriverCumulativeData;
import com.dr.driver.service.entity.DriverRwbSummary;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.mapper.VehicleChargeMapper;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.DriverCumulativeDataService;
import com.dr.driver.service.service.DriverMonthlyStatsService;
import com.dr.driver.service.service.DriverRwbSummaryService;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.OrderService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 累计数据计算定时任务
 * 每天凌晨计算前一天的累计数据并累加到driver_cumulative_data表
 * 同时更新driver_monthly_stats表的月度出勤数据
 * 数据来源：driver_rwb_summary表（昨日数据）
 *
 * 支持参数：
 * - startTime: 开始日期 (yyyy-MM-dd)
 * - endTime: 结束日期 (yyyy-MM-dd)
 * - driverIds: 指定司机ID (逗号分隔)
 * 默认：无参数时计算昨天数据
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CumulativeDataTaskExecutor implements TaskExecutor {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final int MAX_ERROR_LENGTH = 1000;

    private final DriverUserService driverUserService;
    private final DriverRwbSummaryService rwbSummaryService;
    private final DriverCumulativeDataService cumulativeDataService;
    private final DriverMonthlyStatsService monthlyStatsService;
    private final OrderService orderService;
    private final VehicleChargeMapper vehicleChargeMapper;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        StringBuilder errorMessage = new StringBuilder();

        try {
            // 解析参数
            LocalDate startDate;
            LocalDate endDate;
            List<Long> specifiedDriverIds = null;

            String taskParams = task.getTaskParams();
            if (taskParams != null && !taskParams.isEmpty()) {
                JsonNode node = MAPPER.readTree(taskParams);
                String startTimeStr = node.has("startTime") ? node.get("startTime").asText() : null;
                String endTimeStr = node.has("endTime") ? node.get("endTime").asText() : null;

                if (node.has("driverIds")) {
                    specifiedDriverIds = parseDriverIds(node.get("driverIds"));
                }

                startDate = parseDate(startTimeStr, endTimeStr, false);
                endDate = parseDate(startTimeStr, endTimeStr, true);
                log.info("使用参数计算累计数据，日期范围: {} ~ {}", startDate, endDate);
            } else {
                // 默认计算昨天
                startDate = LocalDate.now().minusDays(1);
                endDate = startDate;
                log.info("使用默认计算昨天的累计数据");
            }

            // 查询司机
            List<Long> driverIds = fetchDrivers(specifiedDriverIds);

            if (driverIds.isEmpty()) {
                return TaskResult.success("没有需要计算的司机", null, null, System.currentTimeMillis() - startTime);
            }

            log.info("开始处理 {} 个司机的累计数据，日期范围: {} ~ {}", driverIds.size(), startDate, endDate);

            // 遍历日期范围
            LocalDate currentDate = startDate;
            while (!currentDate.isAfter(endDate)) {
                String calculateDate = currentDate.format(DATE_FORMATTER);
                log.info("计算日期: {}", calculateDate);

                for (Long driverId : driverIds) {
                    try {
                        processDriverData(driverId, calculateDate);
                        successCount.incrementAndGet();
                    } catch (Exception e) {
                        failCount.incrementAndGet();
                        appendError(errorMessage, driverId, e.getMessage(), MAX_ERROR_LENGTH);
                        log.error("处理司机 {} 的累计数据失败: {}", driverId, e.getMessage(), e);
                    }
                }
                currentDate = currentDate.plusDays(1);
            }

            log.info("累计数据计算任务执行完成，成功: {} 个，失败: {} 个", successCount.get(), failCount.get());

            if (failCount.get() > 0) {
                return TaskResult.failure("部分司机累计数据计算失败，成功: " + successCount.get() + ", 失败: " + failCount.get() + ", 错误: " + errorMessage,
                        null, null, System.currentTimeMillis() - startTime, null);
            } else {
                return TaskResult.success("所有司机累计数据计算成功，数量: " + successCount.get(),
                        null, null, System.currentTimeMillis() - startTime);
            }
        } catch (Exception e) {
            log.error("执行累计数据计算任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(),
                    null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    private LocalDate parseDate(String startTimeStr, String endTimeStr, boolean isEnd) {
        if (startTimeStr != null && !startTimeStr.isEmpty() && endTimeStr != null && !endTimeStr.isEmpty()) {
            return isEnd ? LocalDate.parse(endTimeStr, DATE_FORMATTER)
                    : LocalDate.parse(startTimeStr, DATE_FORMATTER);
        } else if (startTimeStr != null && !startTimeStr.isEmpty()) {
            return LocalDate.parse(startTimeStr, DATE_FORMATTER);
        }
        return LocalDate.now().minusDays(1);
    }

    private List<Long> parseDriverIds(JsonNode driverIdsNode) {
        List<Long> list = new java.util.ArrayList<>();
        if (driverIdsNode.isArray()) {
            for (JsonNode idNode : driverIdsNode) {
                list.add(idNode.asLong());
            }
        } else if (driverIdsNode.isTextual()) {
            String driverIdsStr = driverIdsNode.asText();
            if (driverIdsStr != null && !driverIdsStr.isEmpty()) {
                for (String idStr : driverIdsStr.split(",")) {
                    try {
                        list.add(Long.parseLong(idStr.trim()));
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        return list;
    }

    private List<Long> fetchDrivers(List<Long> specifiedDriverIds) {
        if (specifiedDriverIds != null && !specifiedDriverIds.isEmpty()) {
            // 过滤指定司机并检查状态
            return specifiedDriverIds.stream()
                    .filter(id -> {
                        DriverUser user = driverUserService.getById(id);
                        return user != null && user.getAccountStatus() != null && user.getAccountStatus() == 1;
                    })
                    .collect(Collectors.toList());
        }
        // 查询所有状态正常的司机
        return driverUserService.lambdaQuery()
                .eq(DriverUser::getAccountStatus, 1)
                .list()
                .stream()
                .map(DriverUser::getId)
                .collect(Collectors.toList());
    }

    /**
     * 处理单个司机单天的累计数据
     */
    private void processDriverData(Long driverId, String calculateDate) {
        LocalDate date = LocalDate.parse(calculateDate, DATE_FORMATTER);
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.atTime(LocalTime.MAX);

        // 直接从订单表获取数据 - 使用MyBatis聚合查询
        Map<String, Object> dailyStats = orderService.getDailyStatsByDriverId(driverId, dayStart, dayEnd);

        // 从vehicle_charge表获取换电次数(type=2)和充电次数(type=1)
        Integer daySwapCount = vehicleChargeMapper.countByDriverIdAndTimeRangeAndType(driverId, dayStart, dayEnd, 2);
        Integer dayChargeCount = vehicleChargeMapper.countByDriverIdAndTimeRangeAndType(driverId, dayStart, dayEnd, 1);
        if (daySwapCount == null) daySwapCount = 0;
        if (dayChargeCount == null) dayChargeCount = 0;

        // 获取当日数据
        BigDecimal dayMileage = BigDecimal.ZERO;
        BigDecimal dayPosAmount = BigDecimal.ZERO;
        boolean hasWorkDay = false;

        if (dailyStats != null) {
            Long orderCount = dailyStats.get("orderCount") != null ? ((Number) dailyStats.get("orderCount")).longValue() : 0L;
            hasWorkDay = orderCount > 0;

            if (hasWorkDay) {
                dayMileage = dailyStats.get("totalMileage") != null ? (BigDecimal) dailyStats.get("totalMileage") : BigDecimal.ZERO;
                dayPosAmount = dailyStats.get("totalPosAmount") != null ? (BigDecimal) dailyStats.get("totalPosAmount") : BigDecimal.ZERO;

                log.info("司机 {} 日期 {} 从订单表读取: mileage={}, posAmount={}, orderCount={}, hasWorkDay={}",
                        driverId, calculateDate, dayMileage, dayPosAmount, orderCount, hasWorkDay);
            } else {
                log.info("司机 {} 日期 {} 无订单记录", driverId, calculateDate);
            }
        } else {
            log.info("司机 {} 日期 {} 无订单记录", driverId, calculateDate);
        }

        // 调用Service累加数据
        cumulativeDataService.addDailyData(driverId, dayMileage, dayPosAmount, daySwapCount, dayChargeCount, hasWorkDay);

        // 同时更新月度统计数据（根据计算日期确定月份）
        monthlyStatsService.addMonthlyData(driverId, date, dayMileage, dayPosAmount, daySwapCount, hasWorkDay);

        log.debug("司机 {} 日期 {} 累计数据处理完成，换电:{}, 出勤:{}", driverId, calculateDate, daySwapCount, hasWorkDay);
    }

    private void appendError(StringBuilder errorMsg, Long driverId, String reason, int maxLength) {
        if (errorMsg.length() < maxLength) {
            String part = "司机ID:" + driverId + "[" + reason + "];";
            if (errorMsg.length() + part.length() > maxLength) {
                errorMsg.append("...");
            } else {
                errorMsg.append(part);
            }
        }
    }

    @Override
    public String getTaskType() {
        return "CUMULATIVE_DATA";
    }
}