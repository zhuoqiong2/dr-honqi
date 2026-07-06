package com.dr.driver.service.service.impl;

import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.entity.SysScheduleTaskErrorLog;
import com.dr.driver.service.service.TaskService;
import com.dr.driver.service.service.SysScheduleTaskService;
import com.dr.driver.service.service.SysScheduleTaskErrorLogService;
import com.dr.driver.service.schedule.TaskScheduler;
import com.dr.driver.service.schedule.TaskSchedulerFactory;
import com.dr.driver.service.schedule.TaskExecutorFactory;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 定时任务服务实现
 */
@Slf4j
@Service
public class TaskServiceImpl implements TaskService {

    private final SysScheduleTaskService sysScheduleTaskService;
    private final SysScheduleTaskErrorLogService sysScheduleTaskErrorLogService;
    private final TaskScheduler taskScheduler;

    public TaskServiceImpl(
            SysScheduleTaskService sysScheduleTaskService,
            SysScheduleTaskErrorLogService sysScheduleTaskErrorLogService,
            @Qualifier("quartzTaskScheduler") TaskScheduler taskScheduler) {
        this.sysScheduleTaskService = sysScheduleTaskService;
        this.sysScheduleTaskErrorLogService = sysScheduleTaskErrorLogService;
        this.taskScheduler = taskScheduler;
    }

    @Override
    public List<SysScheduleTask> getAllEnabledTasks() {
        LambdaQueryWrapper<SysScheduleTask> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysScheduleTask::getEnableStatus, 1);
        return sysScheduleTaskService.list(queryWrapper);
    }

    @Override
    public List<SysScheduleTask> getAllTasks() {
        log.info("getAllTasks() called, start");
        // 创建一个空的查询条件，确保返回所有任务，包括enableStatus为0的任务
        LambdaQueryWrapper<SysScheduleTask> queryWrapper = new LambdaQueryWrapper<>();
        List<SysScheduleTask> tasks = sysScheduleTaskService.list(queryWrapper);
        log.info("getAllTasks() called, returning {} tasks", tasks.size());
        for (SysScheduleTask task : tasks) {
            log.info("Task: {} (taskCode: {}, enableStatus: {})", task.getTaskName(), task.getTaskCode(), task.getEnableStatus());
        }
        log.info("getAllTasks() called, end");
        return tasks;
    }

    @Override
    public SysScheduleTask getTaskByCode(String taskCode) {
        LambdaQueryWrapper<SysScheduleTask> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysScheduleTask::getTaskCode, taskCode);
        return sysScheduleTaskService.getOne(queryWrapper);
    }

    @Override
    public boolean saveTask(SysScheduleTask task) {
        boolean result = sysScheduleTaskService.save(task);
        if (result && task.getEnableStatus() == 1) {
            // 调度任务
            taskScheduler.scheduleTask(task);
        }
        return result;
    }

    @Override
    public boolean updateTask(SysScheduleTask task) {
        boolean result = sysScheduleTaskService.updateById(task);
        if (result) {
            if (task.getEnableStatus() == 1) {
                // 重新调度任务
                taskScheduler.rescheduleTask(task);
            } else {
                // 取消任务调度
                taskScheduler.unscheduleTask(task.getTaskCode());
            }
        }
        return result;
    }

    @Override
    public boolean deleteTask(String taskCode) {
        // 取消任务调度
        taskScheduler.unscheduleTask(taskCode);
        // 删除任务
        LambdaQueryWrapper<SysScheduleTask> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysScheduleTask::getTaskCode, taskCode);
        return sysScheduleTaskService.remove(queryWrapper);
    }

    @Override
    public boolean updateTaskStatus(String taskCode, Integer taskStatus) {
        SysScheduleTask task = getTaskByCode(taskCode);
        if (task == null) {
            return false;
        }
        task.setTaskStatus(taskStatus);
        return sysScheduleTaskService.updateById(task);
    }

    @Override
    public IPage<SysScheduleTask> pageTasks(Page<SysScheduleTask> page, Map<String, Object> params) {
        LambdaQueryWrapper<SysScheduleTask> queryWrapper = new LambdaQueryWrapper<>();
        
        // 任务名称模糊查询
        if (params.containsKey("taskName") && params.get("taskName") != null && !params.get("taskName").toString().isEmpty()) {
            queryWrapper.like(SysScheduleTask::getTaskName, params.get("taskName"));
        }
        
        // 任务编码精确查询
        if (params.containsKey("taskCode") && params.get("taskCode") != null && !params.get("taskCode").toString().isEmpty()) {
            queryWrapper.eq(SysScheduleTask::getTaskCode, params.get("taskCode"));
        }
        
        // 任务状态精确查询
        if (params.containsKey("taskStatus") && params.get("taskStatus") != null) {
            queryWrapper.eq(SysScheduleTask::getTaskStatus, params.get("taskStatus"));
        }
        
        // 启用状态精确查询
        if (params.containsKey("enableStatus") && params.get("enableStatus") != null) {
            queryWrapper.eq(SysScheduleTask::getEnableStatus, params.get("enableStatus"));
        }
        
        // 按创建时间倒序排序
        queryWrapper.orderByDesc(SysScheduleTask::getCreateTime);
        
        return sysScheduleTaskService.page(page, queryWrapper);
    }

    @Override
    public boolean saveTaskErrorLog(SysScheduleTaskErrorLog errorLog) {
        return sysScheduleTaskErrorLogService.save(errorLog);
    }

    @Override
    public IPage<SysScheduleTaskErrorLog> pageTaskErrorLogs(Page<SysScheduleTaskErrorLog> page, Map<String, Object> params) {
        return sysScheduleTaskErrorLogService.adminScheduleTaskErrorLogPage(page, params);
    }


    @Override
    public void startAllEnabledTasks() {
        try {
            List<SysScheduleTask> tasks = getAllEnabledTasks();
            taskScheduler.scheduleTasks(tasks);
            log.info("Started {} enabled tasks", tasks.size());
        } catch (Exception e) {
            log.warn("Failed to start enabled tasks, maybe database table not exists: {}", e.getMessage());
        }
    }

    @Override
    public void stopAllTasks() {
        // 批量获取所有任务的任务编码，避免加载整个任务对象
        List<SysScheduleTask> tasks = sysScheduleTaskService.list();
        if (tasks.isEmpty()) {
            log.info("No tasks to stop");
            return;
        }
        
        // 并发取消调度任务，提高性能
        tasks.parallelStream().forEach(task -> {
            try {
                taskScheduler.unscheduleTask(task.getTaskCode());
            } catch (Exception e) {
                log.error("Failed to unschedule task: {}", task.getTaskCode(), e);
            }
        });
        
        log.info("Stopped all tasks, total: {}", tasks.size());
    }

    @Override
    public void executeTaskImmediately(String taskCode) {
        SysScheduleTask task = getTaskByCode(taskCode);
        if (task != null) {
            taskScheduler.executeTaskImmediately(task);
        }
    }

    @Override
    public void executeTaskImmediately(String taskCode, String jsonParams) {
        SysScheduleTask task = getTaskByCode(taskCode);
        if (task != null) {
            if (jsonParams != null && !jsonParams.isEmpty()) {
                task.setTaskParams(jsonParams);
            }
            taskScheduler.executeTaskImmediately(task);
        }
    }

    @Override
    public void executeTaskRange(String taskCode, String startDate, String endDate) {
        SysScheduleTask task = getTaskByCode(taskCode);
        if (task == null) {
            return;
        }
        taskScheduler.executeTaskRange(task, startDate, endDate);
    }

    @Override
    public void executeTaskImmediately(String taskCode, java.util.List<Long> driverIds) {
        SysScheduleTask task = getTaskByCode(taskCode);
        if (task != null) {
            if (driverIds != null && !driverIds.isEmpty()) {
                // 转换为逗号分隔的字符串格式
                String driverIdsStr = driverIds.stream()
                        .map(String::valueOf)
                        .collect(java.util.stream.Collectors.joining(","));
                // 保留数据库原有的taskParams，只添加driverIds
                String existingParams = task.getTaskParams();
                String jsonParams;
                if (existingParams != null && !existingParams.isEmpty()) {
                    // 合并参数（简单处理：直接替换）
                    jsonParams = existingParams.replace("\"driverIds\":\"\"", "\"driverIds\":\"" + driverIdsStr + "\"")
                            .replace("\"driverIds\": \"\"", "\"driverIds\": \"" + driverIdsStr + "\"");
                    if (!jsonParams.contains("driverIds")) {
                        jsonParams = jsonParams.substring(0, jsonParams.length() - 1) + ",\"driverIds\":\"" + driverIdsStr + "\"}";
                    }
                } else {
                    jsonParams = "{\"driverIds\":\"" + driverIdsStr + "\"}";
                }
                task.setTaskParams(jsonParams);
            }
            log.info("executeTaskImmediately设置参数: {}", task.getTaskParams());
            taskScheduler.executeTaskImmediately(task);
        }
    }

    @Override
    public void executeTaskImmediately(String taskCode, String date, java.util.List<Long> driverIds) {
        SysScheduleTask task = getTaskByCode(taskCode);
        if (task != null) {
            String jsonParams;
            if (driverIds != null && !driverIds.isEmpty()) {
                // 转换为逗号分隔的字符串格式
                String driverIdsStr = driverIds.stream()
                        .map(String::valueOf)
                        .collect(java.util.stream.Collectors.joining(","));
                jsonParams = "{\"startTime\":\"" + date + "\",\"driverIds\":\"" + driverIdsStr + "\"}";
            } else {
                jsonParams = "{\"startTime\":\"" + date + "\"}";
            }
            task.setTaskParams(jsonParams);
            log.info("executeTaskImmediately(taskCode={}, date={}, driverIds={}) 设置参数: {}", taskCode, date, driverIds, jsonParams);
            taskScheduler.executeTaskImmediately(task);
        }
    }

    @Override
    public void executeTaskRange(String taskCode, String startDate, String endDate, java.util.List<Long> driverIds) {
        SysScheduleTask task = getTaskByCode(taskCode);
        if (task == null) {
            return;
        }
        String jsonParams;
        if (driverIds != null && !driverIds.isEmpty()) {
            // 将 driverIds 转换为逗号分隔的字符串格式
            String driverIdsStr = driverIds.stream()
                    .map(String::valueOf)
                    .collect(java.util.stream.Collectors.joining(","));
            jsonParams = "{\"startTime\":\"" + startDate + "\",\"endTime\":\"" + endDate + "\",\"driverIds\":\"" + driverIdsStr + "\"}";
        } else {
            // 只设置日期，不设置driverIds
            jsonParams = "{\"startTime\":\"" + startDate + "\",\"endTime\":\"" + endDate + "\"}";
        }
        task.setTaskParams(jsonParams);
        log.info("executeTaskRange(taskCode={}, startDate={}, endDate={}, driverIds={}) 设置参数: {}", taskCode, startDate, endDate, driverIds, jsonParams);
        taskScheduler.executeTaskRange(task, startDate, endDate);
    }

    @Override
    public SysScheduleTask getTaskById(Long id) {
        return sysScheduleTaskService.getById(id);
    }

    @Override
    public boolean deleteTaskById(Long id) {
        SysScheduleTask task = sysScheduleTaskService.getById(id);
        if (task == null) {
            return false;
        }
        // 取消任务调度
        taskScheduler.unscheduleTask(task.getTaskCode());
        // 删除任务
        return sysScheduleTaskService.removeById(id);
    }

}
