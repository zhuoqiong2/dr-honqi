package com.dr.driver.service.schedule.executor;

import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.DriverQualityScoreMonthlyService;
import com.dr.driver.service.service.DriverUserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 月度质量评分计算定时任务执行器
 * 每月1号凌晨执行，计算上个月的月度素质评分
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MonthlyQualityScoreTaskExecutor implements TaskExecutor {

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyyMM");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final DriverQualityScoreMonthlyService qualityScoreMonthlyService;
    private final DriverUserService driverUserService;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        try {
            log.info("开始执行月度质量评分计算任务");

            // 解析入参，支持传入scoreMonth指定计算月份
            String scoreMonth = null;
            List<Long> specifiedDriverIds = null;

            if (task.getTaskParams() != null && !task.getTaskParams().isEmpty()) {
                JsonNode node = MAPPER.readTree(task.getTaskParams());
                if (node.has("scoreMonth")) {
                    scoreMonth = node.get("scoreMonth").asText();
                }
                if (node.has("driverIds")) {
                    specifiedDriverIds = new java.util.ArrayList<>();
                    JsonNode driverIdsNode = node.get("driverIds");
                    if (driverIdsNode.isArray()) {
                        // 数组格式: [40,43,11]
                        for (JsonNode idNode : driverIdsNode) {
                            specifiedDriverIds.add(idNode.asLong());
                        }
                    } else if (driverIdsNode.isTextual()) {
                        // 字符串格式: "40,43,11"
                        String driverIdsStr = driverIdsNode.asText();
                        if (driverIdsStr != null && !driverIdsStr.isEmpty()) {
                            String[] ids = driverIdsStr.split(",");
                            for (String id : ids) {
                                try {
                                    specifiedDriverIds.add(Long.parseLong(id.trim()));
                                } catch (Exception ignored) {}
                            }
                        }
                    }
                }
            }

            // 如果没有传入月份，默认计算上个月
            if (scoreMonth == null || scoreMonth.isEmpty()) {
                scoreMonth = LocalDate.now().minusMonths(1).format(MONTH_FORMATTER);
            }

            // 解析计算月份，确定当月起始日期
            YearMonth calcYearMonth = YearMonth.parse(scoreMonth, MONTH_FORMATTER);
            LocalDateTime calcMonthStart = calcYearMonth.atDay(1).atStartOfDay();
            log.info("计算月份: {}, 指定司机: {}, 当月起始日期: {}", scoreMonth, specifiedDriverIds, calcMonthStart);

            // 查询司机列表
            List<Long> driverIds;
            if (specifiedDriverIds != null && !specifiedDriverIds.isEmpty()) {
                driverIds = specifiedDriverIds.stream()
                        .filter(id -> {
                            DriverUser user = driverUserService.getById(id);
                            return user != null && user.getAccountStatus() != null && user.getAccountStatus() == 1;
                        })
                        .collect(Collectors.toList());
            } else {
                driverIds = driverUserService.lambdaQuery()
                        .eq(DriverUser::getAccountStatus, 1)
                        .list()
                        .stream()
                        .filter(user -> {
                            // 排除当月新注册的司机（createTime 在计算月份之后）
                            LocalDateTime createTime = user.getCreateTime();
                            return createTime == null || createTime.isBefore(calcMonthStart);
                        })
                        .map(DriverUser::getId)
                        .collect(Collectors.toList());
            }

            if (driverIds.isEmpty()) {
                return TaskResult.success("没有需要计算的司机", null, null, System.currentTimeMillis() - startTime);
            }

            log.info("开始处理 {} 个司机的月度质量评分，月份: {}", driverIds.size(), scoreMonth);

            // 逐个计算每个司机的月度数据
            for (Long driverId : driverIds) {
                try {
                    boolean success = qualityScoreMonthlyService.calculateAndSaveMonthlySummary(driverId, scoreMonth);
                    if (success) {
                        successCount.incrementAndGet();
                    } else {
                        log.warn("司机 {} 月份 {} 计算失败", driverId, scoreMonth);
                        failCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    log.error("处理司机 {} 的月度质量评分失败: {}", driverId, e.getMessage(), e);
                    failCount.incrementAndGet();
                }
            }

            log.info("月度质量评分计算完成，月份: {}，成功: {}，失败: {}",
                    scoreMonth, successCount.get(), failCount.get());

            // 构建结果
            int finalSuccessCount = successCount.get();
            int finalFailCount = failCount.get();

            if (finalFailCount > 0) {
                return TaskResult.failure("部分失败(成功:" + finalSuccessCount + ",失败:" + finalFailCount + ")",
                        null, null, System.currentTimeMillis() - startTime, null);
            } else {
                return TaskResult.success("全部成功,数量:" + finalSuccessCount,
                        null, null, System.currentTimeMillis() - startTime);
            }


        } catch (Exception e) {
            log.error("执行月度质量评分计算任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(),
                    null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    @Override
    public String getTaskType() {
        return "QUALITY_SCORE_MONTHLY";
    }
}