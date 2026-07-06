package com.dr.driver.service.schedule.executor;

import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.clients.charginghub.model.request.ChargingHubPlanQuotaRequest;
import com.dr.driver.common.clients.charginghub.model.response.ChargingHubPlanQuotaResponse;
import com.dr.driver.common.clients.charginghub.strategy.ChargingHubPlanQuotaStrategy;
import com.dr.driver.common.common.constant.SysDictCodeConstant;
import com.dr.driver.service.entity.ChargingHubQuota;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.ChargingHubQuotaService;
import com.dr.driver.service.service.SysDictService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * ChargingHub配额同步定时任务执行器
 * 每天凌晨12:30执行，从字典获取KW值配置，查询ChargingHub配额并保存到数据库
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChargingHubQuotaSyncTaskExecutor implements TaskExecutor {

    @Value("${charging-hub.client-id:DRAGONRISE}")
    private String clientId;

    private static final String UNIT = "KW";

    private final ChargingHubPlanQuotaStrategy quotaStrategy;
    private final ChargingHubQuotaService quotaService;
    private final SysDictService sysDictService;

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        StringBuilder errorMessage = new StringBuilder();

        try {
            // 从字典获取KW值配置
            String kwValuesStr = sysDictService.getDictValue(SysDictCodeConstant.CHARGING_HUB_QUOTA_KW_VALUES, "10");
            List<Integer> kwValues = parseKwValues(kwValuesStr);

            if (kwValues.isEmpty()) {
                return TaskResult.failure("未配置KW值字典", null, null, System.currentTimeMillis() - startTime, null);
            }

            log.info("开始同步ChargingHub配额，KW值列表: {}", kwValues);

            // 查询配额并保存
            LocalDate today = LocalDate.now();

            for (Integer kwValue : kwValues) {
                try {
                    // 调用ChargingHub查询配额
                    ChargingHubPlanQuotaRequest request = new ChargingHubPlanQuotaRequest();
                    request.setClientId(clientId);
                    request.setUnit(UNIT);
                    request.setValue(kwValue);

                    log.info("查询配额: clientId={}, unit={}, value={}", clientId, UNIT, kwValue);

                    CommonResponse<ChargingHubPlanQuotaResponse> response = quotaStrategy.invoke(request);

                    if (response.isSuccess() && response.getData() != null) {
                        ChargingHubPlanQuotaResponse quotaResponse = response.getData();

                        // 保存配额到数据库
                        ChargingHubQuota quota = new ChargingHubQuota();
                        quota.setUnit(UNIT);
                        quota.setQuotaValue(kwValue);
                        quota.setTotalQuota(quotaResponse.getTotal());
                        quota.setRemainingQuota(quotaResponse.getRemaining());
                        quota.setQuotaDate(today);
                        quota.setCreateTime(LocalDateTime.now());

                        boolean saved = quotaService.saveOrUpdateQuota(quota);
                        if (saved) {
                            successCount.incrementAndGet();
                            log.info("KW={} 配额同步成功，总配额: {}, 剩余: {}", kwValue, quotaResponse.getTotal(), quotaResponse.getRemaining());
                        } else {
                            failCount.incrementAndGet();
                            appendError(errorMessage, kwValue, "保存失败", 500);
                        }
                    } else {
                        failCount.incrementAndGet();
                        appendError(errorMessage, kwValue, "查询失败: " + response.getMsg(), 500);
                        log.warn("KW={} 配额查询失败: {}", kwValue, response.getMsg());
                    }
                } catch (Exception e) {
                    failCount.incrementAndGet();
                    appendError(errorMessage, kwValue, e.getMessage(), 500);
                    log.error("KW={} 配额同步异常: {}", kwValue, e.getMessage(), e);
                }
            }

            if (failCount.get() > 0) {
                return TaskResult.failure("部分失败，成功:" + successCount.get() + "，失败:" + failCount.get() + "，" + errorMessage,
                        null, null, System.currentTimeMillis() - startTime, null);
            }
            return TaskResult.success("全部成功，数量:" + successCount.get(), null, null, System.currentTimeMillis() - startTime);

        } catch (Exception e) {
            log.error("ChargingHub配额同步任务异常: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(), null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    private List<Integer> parseKwValues(String kwValuesStr) {
        try {
            if (kwValuesStr == null || kwValuesStr.isEmpty()) {
                return Arrays.asList(10);
            }
            List<Integer> result = new ArrayList<>();
            for (String s : kwValuesStr.split(",")) {
                String trimmed = s.trim();
                if (!trimmed.isEmpty()) {
                    result.add(Integer.parseInt(trimmed));
                }
            }
            // 去重并排序
            List<Integer> reduplicated = result.stream().distinct().sorted().collect(Collectors.toList());
            return reduplicated.isEmpty() ? Arrays.asList(10) : reduplicated;
        } catch (Exception e) {
            log.error("解析KW值失败: {}", kwValuesStr, e);
            return Collections.singletonList(10);
        }
    }

    private void appendError(StringBuilder errorMsg, Integer kwValue, String reason, int maxLength) {
        if (errorMsg.length() < maxLength) {
            String part = "KW=" + kwValue + "[" + reason + "];";
            if (errorMsg.length() + part.length() > maxLength) {
                errorMsg.append("...");
            } else {
                errorMsg.append(part);
            }
        }
    }

    @Override
    public String getTaskType() {
        return "CHARGING_HUB_QUOTA_SYNC";
    }
}