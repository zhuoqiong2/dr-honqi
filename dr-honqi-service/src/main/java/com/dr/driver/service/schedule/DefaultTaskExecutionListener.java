package com.dr.driver.service.schedule;

import com.dr.driver.service.entity.SysScheduleTask;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 默认任务执行监听器
 */
@Slf4j
@RequiredArgsConstructor
public class DefaultTaskExecutionListener implements TaskExecutionListener {

    private final TaskMonitorService taskMonitorService;

    @Override
    public void beforeExecution(SysScheduleTask task) {
        log.info("Task execution started: {}", task.getTaskCode());
        // 记录任务开始执行
        taskMonitorService.recordTaskStart(task);
    }

    @Override
    public void afterExecution(SysScheduleTask task, TaskResult result) {
        if (result.isSuccess()) {
            log.info("Task execution completed successfully: {}, duration: {}ms", task.getTaskCode(), result.getDuration());
            // 记录任务执行成功
            taskMonitorService.recordTaskComplete(task, true, result.getDuration());
        } else {
            log.error("Task execution completed with failure: {}, message: {}", task.getTaskCode(), result.getMessage());
            // 记录任务执行失败
            taskMonitorService.recordTaskComplete(task, false, result.getDuration());
        }
    }

    @Override
    public void onException(SysScheduleTask task, TaskResult result) {
        log.error("Task execution failed with exception: {}", task.getTaskCode(), result.getException());
        // 记录任务执行异常
        if (result.getException() != null) {
            taskMonitorService.recordTaskComplete(task, false, result.getDuration());
        }
    }

}
