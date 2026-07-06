package com.dr.driver.service.schedule.executor;

import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.DriverRwbDailyService;
import com.dr.driver.service.service.DriverUserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 每日RWB产出计算定时任务执行器
 * 每天凌晨计算前一天的RWB产出
 * 计算公式：
 * - 里程挖矿 = 里程 × 单位里程RWB × 等级倍率 × 质素系数
 * - POS交易挖矿 = POS交易额 × 交易返佣比例 × 等级倍率 × 质素系数
 * - 换电奖励 = 换电次数 × 单次奖励RWB
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RwbDailyOutputTaskExecutor implements TaskExecutor {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final int MAX_ERROR_LENGTH = 1000;

    private final DriverRwbDailyService rwbDailyService;
    private final DriverUserService driverUserService;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        StringBuilder errorMessage = new StringBuilder();
        final int MAX_ERROR_LENGTH = 1000;

        try {
            // 解析任务参数，支持JSON格式：{"startTime":"yyyy-MM-dd","endTime":"yyyy-MM-dd"}
            LocalDate startDate;
            LocalDate endDate;
            List<Long> specifiedDriverIds = null;
            String taskParams = task.getTaskParams();

            if (taskParams != null && !taskParams.isEmpty()) {
                JsonNode node = MAPPER.readTree(taskParams);
                String startTimeStr = node.has("startTime") ? node.get("startTime").asText() : null;
                String endTimeStr = node.has("endTime") ? node.get("endTime").asText() : null;

                // 解析指定的司机ID（支持数组和逗号分隔字符串）
                if (node.has("driverIds")) {
                    specifiedDriverIds = parseDriverIds(node.get("driverIds"));
                }

                // 调试日志
                log.info("解析参数 - startTimeStr: {}, endTimeStr: {}, driverIds: {}", startTimeStr, endTimeStr, specifiedDriverIds);

                startDate = parseDate(startTimeStr, endTimeStr, false);
                endDate = parseDate(startTimeStr, endTimeStr, true);
            } else {
                startDate = LocalDate.now().minusDays(1);
                endDate = startDate;
            }

            // 查询指定的司机或所有状态正常的司机
            List<Long> driverIds = fetchDrivers(specifiedDriverIds);

            if (driverIds.isEmpty()) {
                return TaskResult.success("没有需要计算的司机", null, null, System.currentTimeMillis() - startTime);
            }

            log.info("开始处理 {} 个司机的每日RWB产出，日期范围: {} ~ {}", driverIds.size(), startDate, endDate);
            log.info("实际执行司机IDs: {}", driverIds);
            if (specifiedDriverIds != null && !specifiedDriverIds.isEmpty()) {
                log.info("指定司机IDs: {}", specifiedDriverIds);
            }

            // 遍历日期范围，逐天执行
            LocalDate currentDate = startDate;
            while (!currentDate.isAfter(endDate)) {
                String calculateDateStr = currentDate.format(DATE_FORMATTER);
                log.info("计算日期: {}", calculateDateStr);

                for (Long driverId : driverIds) {
                    executeForDriver(driverId, calculateDateStr, successCount, failCount, errorMessage, MAX_ERROR_LENGTH);
                }
                currentDate = currentDate.plusDays(1);
            }

            return buildResult(successCount, failCount, errorMessage, startTime);
        } catch (Exception e) {
            log.error("执行每日RWB产出计算任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(), null, null, System.currentTimeMillis() - startTime, e);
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

    private void executeForDriver(Long driverId, String calculateDateStr, AtomicInteger successCount,
                              AtomicInteger failCount, StringBuilder errorMessage, int maxLength) {
        try {
            boolean success = rwbDailyService.calculateAndSaveDailyRwb(driverId, LocalDate.parse(calculateDateStr));
            if (success) {
                successCount.incrementAndGet();
            } else {
                appendError(errorMessage, failCount, driverId, "每日RWB计算失败", maxLength);
            }
        } catch (Exception e) {
            appendError(errorMessage, failCount, driverId, e.getMessage(), maxLength);
            log.error("处理司机 {} 的每日RWB产出计算失败: {}", driverId, e.getMessage(), e);
        }
    }

    private void appendError(StringBuilder errorMsg, AtomicInteger failCount, Long driverId, String reason, int maxLength) {
        failCount.incrementAndGet();
        if (errorMsg.length() < maxLength) {
            String part = "司机ID:" + driverId + "[" + reason + "];";
            if (errorMsg.length() + part.length() > maxLength) {
                errorMsg.append("...");
            } else {
                errorMsg.append(part);
            }
        }
    }

    private TaskResult buildResult(AtomicInteger successCount, AtomicInteger failCount, StringBuilder errorMessage, long startTime) {
        if (failCount.get() > 0) {
            return TaskResult.failure("部分失败，成功:" + successCount.get() + "，失败:" + failCount.get(),
                    null, null, System.currentTimeMillis() - startTime, null);
        }
        return TaskResult.success("全部成功，数量:" + successCount.get(), null, null, System.currentTimeMillis() - startTime);
    }

    @Override
    public String getTaskType() {
        return "RWB_DAILY_OUTPUT";
    }
}
