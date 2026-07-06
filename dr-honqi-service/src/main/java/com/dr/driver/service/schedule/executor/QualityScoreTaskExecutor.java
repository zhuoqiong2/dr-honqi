package com.dr.driver.service.schedule.executor;

import cn.hutool.core.util.ObjectUtil;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.DriverQualityScoreSummaryService;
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
 * 质量评分计算定时任务执行器
 * 用于定时计算司机的质量评分
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class QualityScoreTaskExecutor implements TaskExecutor {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final int MAX_ERROR_MSG_LENGTH = 1000;

    private final DriverQualityScoreSummaryService qualityScoreSummaryService;
    private final DriverUserService driverUserService;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        // 限制错误信息长度，防止数据库溢出
        StringBuilder errorMessage = new StringBuilder();
        final int MAX_ERROR_MSG_LENGTH = 1000;

        try {
            log.info("开始执行质量评分计算任务");

            // 1. 解析参数逻辑简化
            LocalDate startDate;
            LocalDate endDate;
            List<Long> specifiedDriverIds = null;

            if (task.getTaskParams() != null && !task.getTaskParams().isEmpty()) {
                JsonNode node = MAPPER.readTree(task.getTaskParams());
                String startTimeStr = node.has("startTime") ? node.get("startTime").asText() : null;
                String endTimeStr = node.has("endTime") ? node.get("endTime").asText() : null;

                // 解析司机ID
                if (node.has("driverIds")) {
                    JsonNode driverIdsNode = node.get("driverIds");
                    specifiedDriverIds = new java.util.ArrayList<>();
                    if (driverIdsNode.isArray()) {
                        for (JsonNode idNode : driverIdsNode) specifiedDriverIds.add(idNode.asLong());
                    } else {
                        String[] ids = driverIdsNode.asText().split(",");
                        for (String id : ids) {
                            try { specifiedDriverIds.add(Long.parseLong(id.trim())); } catch (Exception ignored) {}
                        }
                    }
                }

                // 确定日期范围
            log.info("解析参数 - startTimeStr: {}, endTimeStr: {}, driverIds: {}", startTimeStr, endTimeStr, specifiedDriverIds);
            if (startTimeStr != null && endTimeStr != null) {
                    startDate = LocalDate.parse(startTimeStr, DATE_FORMATTER);
                    endDate = LocalDate.parse(endTimeStr, DATE_FORMATTER);
                } else if (startTimeStr != null) {
                    startDate = LocalDate.parse(startTimeStr, DATE_FORMATTER);
                    endDate = startDate;
                } else {
                    startDate = LocalDate.now().minusDays(1);
                    endDate = startDate;
                }
            } else {
                // 默认逻辑
                startDate = LocalDate.now().minusDays(1);
                endDate = startDate;
            }

            // 2. 优化查询逻辑
            List<Long> driverIds;
            if (ObjectUtil.isNotEmpty(specifiedDriverIds)) {
                // 使用Service的lambdaQuery批量查询指定司机
                driverIds = specifiedDriverIds.stream()
                        .filter(id -> {
                            DriverUser user = driverUserService.getById(id);
                            return user != null && user.getAccountStatus() != null && user.getAccountStatus() == 1;
                        })
                        .collect(Collectors.toList());
                log.info("指定司机执行，原始ID数: {}, 过滤后有效: {}, 实际执行driverIds: {}", specifiedDriverIds.size(), driverIds.size(), driverIds);
            } else {
                // 查询所有状态正常的司机
                driverIds = driverUserService.lambdaQuery()
                        .eq(DriverUser::getAccountStatus, 1)
                        .list()
                        .stream()
                        .map(DriverUser::getId)
                        .collect(Collectors.toList());
            }

            if (driverIds.isEmpty()) {
                return TaskResult.success("没有需要计算的司机", null, null, System.currentTimeMillis() - startTime);
            }

            log.info("开始处理 {} 个司机的质量评分，日期范围: {} ~ {}", driverIds.size(), startDate, endDate);
            log.info("实际执行司机IDs: {}", driverIds);
            log.debug("指定司机IDs: {}", specifiedDriverIds);

            // 3. 执行计算
            LocalDate currentDate = startDate;
            while (!currentDate.isAfter(endDate)) {
                String calculateDateStr = currentDate.format(DATE_FORMATTER);
                log.info("计算日期: {}", calculateDateStr);

                for (Long driverId : driverIds) {
                    try {
                        boolean success = qualityScoreSummaryService.calculateAndUpdateDailySummary(driverId, calculateDateStr);
                        if (success) {
                            successCount.incrementAndGet();
                        } else {
                            // 记录失败原因
                            log.warn("司机 {} 日期 {} 计算失败，未生成数据", driverId, calculateDateStr);
                            failCount.incrementAndGet();
                        }
                    } catch (Exception e) {
                        handleFailure(failCount, errorMessage, driverId, e.getMessage(), MAX_ERROR_MSG_LENGTH);
                        log.error("处理司机 {} 的质量评分失败: {}", driverId, e.getMessage(), e);
                    }
                }
                log.info("日期 {} 计算完成，成功: {}, 失败: {}", calculateDateStr, successCount.get(), failCount.get());
                currentDate = currentDate.plusDays(1);
            }

            // 4. 构建结果
            return buildResult(successCount, failCount, errorMessage, startTime);

        } catch (Exception e) {
            log.error("执行质量评分计算任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(), null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    // 提取辅助方法处理错误信息截断
    private void handleFailure(AtomicInteger failCount, StringBuilder errorMsg, Long driverId, String reason, int maxLength) {
        failCount.incrementAndGet();
        if (errorMsg.length() < maxLength) {
            String part = "司机ID:" + driverId + "[" + reason + "];";
            if (errorMsg.length() + part.length() > maxLength) {
                errorMsg.append("..."); // 标记被截断
            } else {
                errorMsg.append(part);
            }
        }
    }

    private TaskResult buildResult(AtomicInteger successCount, AtomicInteger failCount, StringBuilder errorMessage, long startTime) {
        int finalSuccessCount = successCount.get();
        int finalFailCount = failCount.get();
        String finalErrorMessage = errorMessage.length() > 0 ? errorMessage.toString() : null;

        if (finalFailCount > 0) {
            return TaskResult.failure("部分失败(成功:" + finalSuccessCount + ",失败:" + finalFailCount + ")", null, null, System.currentTimeMillis() - startTime, null);
        } else {
            return TaskResult.success("全部成功,数量:" + finalSuccessCount, null, null, System.currentTimeMillis() - startTime);
        }
    }

    @Override
    public String getTaskType() {
        return "QUALITY_SCORE";
    }
}
