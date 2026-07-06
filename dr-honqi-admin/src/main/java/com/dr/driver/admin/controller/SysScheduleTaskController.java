package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.admin.dto.ExecuteType;
import com.dr.driver.admin.dto.TaskExecuteParams;
import com.dr.driver.admin.dto.request.TaskExecuteRequest;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.service.SysScheduleTaskService;
import com.dr.driver.service.service.TaskService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * 定时任务管理
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-28
 */
@Slf4j
@Tag(name = "定时任务管理")
@RestController
@RequestMapping("/schedule/task")
@RequiredArgsConstructor
public class SysScheduleTaskController {

    private final SysScheduleTaskService sysScheduleTaskService;
    private final TaskService taskService;

    @GetMapping("/list")
    @Operation(summary = "获取定时任务列表")
    // @RequirePermission("schedule:task:list")
    @TokenRequired
    public ApiResult<List<SysScheduleTask>> list() {
        List<SysScheduleTask> list = sysScheduleTaskService.list();
        return ApiResult.success(list);
    }

    @GetMapping("/get/{id}")
    @Operation(summary = "根据ID获取定时任务")
    @TokenRequired
    public ApiResult<SysScheduleTask> get(@PathVariable Long id) {
        SysScheduleTask task = sysScheduleTaskService.getById(id);
        return ApiResult.success(task);
    }

    @PostMapping("/save")
    @Operation(summary = "保存定时任务")
    @TokenRequired
    public ApiResult<Boolean> save(@Valid @RequestBody SysScheduleTask task) {
        boolean result = sysScheduleTaskService.save(task);
        return ApiResult.success(result);
    }

    @PutMapping("/update")
    @Operation(summary = "修改定时任务")
    @TokenRequired
    public ApiResult<Boolean> update(@Valid @RequestBody SysScheduleTask task) {
        // 调用TaskService更新，会触发调度器的立即生效
        boolean result = taskService.updateTask(task);
        return ApiResult.success(result);
    }

    @PutMapping("/updateEnableStatus")
    @Operation(summary = "修改定时任务启用状态（立即生效）")
    @TokenRequired
    public ApiResult<Boolean> updateEnableStatus(@RequestParam Long id, @RequestParam Integer enableStatus) {
        // 获取任务
        SysScheduleTask task = sysScheduleTaskService.getById(id);
        if (task == null) {
            return ApiResult.fail("任务不存在");
        }

        // 更新启用状态
        task.setEnableStatus(enableStatus);

        // 调用TaskService更新，会触发调度器的立即生效
        boolean result = taskService.updateTask(task);

        if (result) {
            String statusText = enableStatus == 1 ? "启用" : "禁用";
            return ApiResult.success("任务" + statusText + "成功", null);
        } else {
            return ApiResult.fail("任务状态更新失败");
        }
    }

    @PostMapping("/execute")
    @Operation(summary = "手动执行定时任务")
    @TokenRequired
    public ApiResult<String> execute(@Valid @RequestBody TaskExecuteRequest request) {
        // 获取任务
        SysScheduleTask task = sysScheduleTaskService.getById(request.getId());
        if (task == null) {
            return ApiResult.fail("任务不存在");
        }

        String taskParams = request.getTaskParams();
        String taskCode = task.getTaskCode();

        try {
            // 无参数执行（计算昨天）
            if (taskParams == null || taskParams.isEmpty()) {
                taskService.executeTaskImmediately(taskCode);
                return ApiResult.success("任务已开始执行（默认计算昨天）");
            }

            // 解析JSON参数
            ObjectMapper mapper = new ObjectMapper();
            JsonNode node = mapper.readTree(taskParams);
            String startTime = getTextValue(node, "startTime");
            String endTime = getTextValue(node, "endTime");
            String scoreMonth = getTextValue(node, "scoreMonth");
            List<Long> driverIds = parseDriverIds(node.get("driverIds"));
            List<Long> vids = parseDriverIds(node.get("vids"));
            List<Long> orderIds = parseDriverIds(node.get("orderIds"));

            // 构建执行参数
            TaskExecuteParams executeParams = buildExecuteParams(startTime, endTime, driverIds, vids, scoreMonth, orderIds);
            if (executeParams == null) {
                return ApiResult.fail("taskParams格式错误，请检查参数组合");
            }

            // 执行任务
            String message = executeTask(taskCode, executeParams);
            return ApiResult.success(message);

        } catch (Exception e) {
            return ApiResult.fail("执行任务失败: " + e.getMessage());
        }
    }

    /**
     * 解析driverIds（支持数组和逗号分隔字符串）
     */
    private List<Long> parseDriverIds(JsonNode driverIdsNode) {
        if (driverIdsNode == null) {
            return null;
        }
        List<Long> driverIds = new ArrayList<>();
        if (driverIdsNode.isArray()) {
            for (JsonNode idNode : driverIdsNode) {
                driverIds.add(idNode.asLong());
            }
        } else if (driverIdsNode.isTextual()) {
            String driverIdsStr = driverIdsNode.asText();
            if (driverIdsStr != null && !driverIdsStr.isEmpty()) {
                for (String idStr : driverIdsStr.split(",")) {
                    try {
                        driverIds.add(Long.parseLong(idStr.trim()));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return driverIds.isEmpty() ? null : driverIds;
    }

    /**
     * 获取文本值
     */
    private String getTextValue(JsonNode node, String fieldName) {
        if (node.has(fieldName) && !node.get(fieldName).isNull()) {
            String value = node.get(fieldName).asText();
            return value.isEmpty() ? null : value;
        }
        return null;
    }

    /**
     * 构建执行参数
     */
    private TaskExecuteParams buildExecuteParams(String startTime, String endTime, List<Long> driverIds, List<Long> vids, String scoreMonth, List<Long> orderIds) {
        // 只有endTime是无效的（但有orderIds时除外）
        if (endTime != null && startTime == null && (orderIds == null || orderIds.isEmpty())) {
            return null;
        }

        TaskExecuteParams params = new TaskExecuteParams();
        params.setDriverIds(driverIds);
        params.setScoreMonth(scoreMonth);
        params.setOrderIds(orderIds);

        // ORDER_SPLIT任务特殊处理：有orderIds时直接返回
        if (orderIds != null && !orderIds.isEmpty()) {
            params.setVids(vids);
            params.setType(ExecuteType.NORMAL);
            return params;
        } else if (vids != null && !vids.isEmpty()) {
            params.setVids(vids);
            params.setType(ExecuteType.NORMAL);
            // 同时设置时间参数
            params.setStartTime(startTime);
            params.setEndTime(endTime);
        } else if (startTime != null && endTime != null) {
            // 范围执行
            params.setType(ExecuteType.RANGE);
            params.setStartTime(startTime);
            params.setEndTime(endTime);
        } else if (startTime != null) {
            // 单日执行
            params.setType(ExecuteType.SINGLE_DAY);
            params.setStartTime(startTime);
        } else if (driverIds != null || scoreMonth != null) {
            // 只指定了driverIds或scoreMonth
            params.setType(ExecuteType.NORMAL);
        } else {
            return null;
        }
        return params;
    }

    /**
     * 执行任务
     */
    private String executeTask(String taskCode, TaskExecuteParams params) {
        List<Long> driverIds = params.getDriverIds();
        String startTime = params.getStartTime();
        String endTime = params.getEndTime();
        String scoreMonth = params.getScoreMonth();

        switch (params.getType()) {
            case RANGE:
                // BJB_VEHICLE_HISTORY和POS_SETTLE任务不使用executeTaskRange(会逐天替换日期)
                if (("BJB_VEHICLE_HISTORY".equals(taskCode) || "POS_SETTLE".equals(taskCode)) && driverIds != null && !driverIds.isEmpty()) {
                    String driverIdsStr = driverIds.stream().map(String::valueOf).collect(Collectors.joining(","));
                    String jsonParams = "{\"startTime\":\"" + startTime + "\",\"endTime\":\"" + endTime + "\",\"driverIds\":\"" + driverIdsStr + "\"}";
                    if (params.getVids() != null && !params.getVids().isEmpty()) {
                        String vidsStr = params.getVids().stream().map(String::valueOf).collect(Collectors.joining(","));
                        jsonParams = "{\"startTime\":\"" + startTime + "\",\"endTime\":\"" + endTime + "\",\"driverIds\":\"" + driverIdsStr + "\",\"vids\":\"" + vidsStr + "\"}";
                    }
                    taskService.executeTaskImmediately(taskCode, jsonParams);
                    log.info("{}任务执行: {}", taskCode, jsonParams);
                    return "任务已开始执行: " + startTime + " 至 " + endTime + "，指定司机: " + driverIds;
                }
                if (params.getVids() != null && !params.getVids().isEmpty()) {
                    // 有vids时，构造完整参数
                    String vidsStr = params.getVids().stream().map(String::valueOf).collect(Collectors.joining(","));
                    String jsonParams = "{\"startTime\":\"" + startTime + "\",\"endTime\":\"" + endTime + "\",\"vids\":\"" + vidsStr + "\"}";
                    if (driverIds != null && !driverIds.isEmpty()) {
                        String driverIdsStr = driverIds.stream().map(String::valueOf).collect(Collectors.joining(","));
                        jsonParams = "{\"startTime\":\"" + startTime + "\",\"endTime\":\"" + endTime + "\",\"driverIds\":\"" + driverIdsStr + "\",\"vids\":\"" + vidsStr + "\"}";
                    }
                    taskService.executeTaskImmediately(taskCode, jsonParams);
                    return "任务已开始执行: " + startTime + " 至 " + endTime + "，车辆: " + params.getVids()
                            + (driverIds != null && !driverIds.isEmpty() ? "，指定司机: " + driverIds : "");
                } else if (driverIds != null && !driverIds.isEmpty()) {
                    taskService.executeTaskRange(taskCode, startTime, endTime, driverIds);
                } else {
                    taskService.executeTaskRange(taskCode, startTime, endTime);
                }
                return "任务范围执行已开始: " + startTime + " 至 " + endTime
                        + (driverIds != null && !driverIds.isEmpty() ? "，指定司机: " + driverIds : "");

            case SINGLE_DAY:
                if (driverIds != null && !driverIds.isEmpty()) {
                    taskService.executeTaskImmediately(taskCode, startTime, driverIds);
                } else {
                    taskService.executeTaskImmediately(taskCode, "{\"startTime\":\"" + startTime + "\"}");
                }
                return "任务已开始执行: " + startTime
                        + (driverIds != null && !driverIds.isEmpty() ? "，指定司机: " + driverIds : "");

            case NORMAL:
                // ORDER_SPLIT任务特殊处理：有orderIds时分到NORMAL类型
                if ("ORDER_SPLIT".equals(taskCode) && params.getOrderIds() != null && !params.getOrderIds().isEmpty()) {
                    String orderIdsStr = params.getOrderIds().stream().map(String::valueOf).collect(Collectors.joining(","));
                    String jsonParams = "{\"orderIds\":\"" + orderIdsStr + "\"}";
                    taskService.executeTaskImmediately(taskCode, jsonParams);
                    log.info("ORDER_SPLIT任务执行: {}", jsonParams);
                    return "任务已开始执行，指定订单: " + params.getOrderIds();
                }

                // BJB_VEHICLE_HISTORY任务特殊处理：支持driverIds、vids、startTime、endTime
                if ("BJB_VEHICLE_HISTORY".equals(taskCode) && driverIds != null && !driverIds.isEmpty()
                        && params.getVids() != null && !params.getVids().isEmpty()) {
                    String driverIdsStr = driverIds.stream().map(String::valueOf).collect(Collectors.joining(","));
                    String vidsStr = params.getVids().stream().map(String::valueOf).collect(Collectors.joining(","));
                    String jsonParams = "{\"driverIds\":\"" + driverIdsStr + "\",\"vids\":\"" + vidsStr + "\",\"startTime\":\"" + startTime + "\",\"endTime\":\"" + endTime + "\"}";
                    taskService.executeTaskImmediately(taskCode, jsonParams);
                    log.info("BJB_VEHICLE_HISTORY任务执行: {}", jsonParams);
                    return "任务已开始执行，指定司机: " + driverIds + "，车辆: " + params.getVids() + "，时间: " + startTime + " 至 " + endTime;
                }

                // BJB_VEHICLE_HISTORY任务支持：只有driverIds，有startTime/endTime
                if ("BJB_VEHICLE_HISTORY".equals(taskCode) && driverIds != null && !driverIds.isEmpty()
                        && startTime != null && !startTime.isEmpty()) {
                    String driverIdsStr = driverIds.stream().map(String::valueOf).collect(Collectors.joining(","));
                    String jsonParams = "{\"driverIds\":\"" + driverIdsStr + "\",\"startTime\":\"" + startTime + "\",\"endTime\":\"" + endTime + "\"}";
                    taskService.executeTaskImmediately(taskCode, jsonParams);
                    log.info("BJB_VEHICLE_HISTORY任务执行: {}", jsonParams);
                    return "任务已开始执行，指定司机: " + driverIds + "，时间: " + startTime + " 至 " + endTime;
                }

                // POS_SETTLE任务支持：driverIds、vids、startTime、endTime
                if ("POS_SETTLE".equals(taskCode) && params.getVids() != null && !params.getVids().isEmpty()) {
                    String vidsStr = params.getVids().stream().map(String::valueOf).collect(Collectors.joining(","));
                    String jsonParams;
                    if (driverIds != null && !driverIds.isEmpty()) {
                        String driverIdsStr = driverIds.stream().map(String::valueOf).collect(Collectors.joining(","));
                        jsonParams = "{\"startTime\":\"" + startTime + "\",\"endTime\":\"" + endTime + "\",\"driverIds\":\"" + driverIdsStr + "\",\"vids\":\"" + vidsStr + "\"}";
                    } else {
                        jsonParams = "{\"startTime\":\"" + startTime + "\",\"endTime\":\"" + endTime + "\",\"vids\":\"" + vidsStr + "\"}";
                    }
                    taskService.executeTaskImmediately(taskCode, jsonParams);
                    log.info("POS_SETTLE任务执行: {}", jsonParams);
                    return "任务已开始执行: " + startTime + " 至 " + endTime + "，车辆: " + params.getVids()
                            + (driverIds != null && !driverIds.isEmpty() ? "，指定司机: " + driverIds : "");
                }

                if (scoreMonth != null && !scoreMonth.isEmpty() && driverIds != null && !driverIds.isEmpty()) {
                    // 有scoreMonth和driverIds的情况
                    String driverIdsStr = driverIds.stream().map(String::valueOf).collect(Collectors.joining(","));
                    String jsonParams = "{\"scoreMonth\":\"" + scoreMonth + "\",\"driverIds\":\"" + driverIdsStr + "\"}";
                    taskService.executeTaskImmediately(taskCode, jsonParams);
                    return "任务已开始执行，指定司机: " + driverIds + "，月份: " + scoreMonth;
                } else if (driverIds != null && !driverIds.isEmpty()) {
                    // POS_SETTLE任务有startTime/endTime时，构造完整参数
                    if ("POS_SETTLE".equals(taskCode) && startTime != null && !startTime.isEmpty()) {
                        String driverIdsStr = driverIds.stream().map(String::valueOf).collect(Collectors.joining(","));
                        String jsonParams = "{\"startTime\":\"" + startTime + "\",\"endTime\":\"" + (endTime != null ? endTime : startTime) + "\",\"driverIds\":\"" + driverIdsStr + "\"}";
                        taskService.executeTaskImmediately(taskCode, jsonParams);
                        log.info("POS_SETTLE任务执行: {}", jsonParams);
                        return "任务已开始执行: " + startTime + " 至 " + endTime + "，指定司机: " + driverIds;
                    }
                    taskService.executeTaskImmediately(taskCode, driverIds);
                    String msg = "任务已开始执行，指定司机: " + driverIds;
                    if (scoreMonth != null) {
                        msg += "，月份: " + scoreMonth;
                    }
                    return msg;
                } else {
                    // 只有scoreMonth的情况
                    taskService.executeTaskImmediately(taskCode, "{\"scoreMonth\":\"" + scoreMonth + "\"}");
                    return "任务已开始执行，月份: " + scoreMonth;
                }

            default:
                return "未知执行类型";
        }
    }

    }
