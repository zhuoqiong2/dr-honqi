package com.dr.driver.service.schedule;

import com.dr.driver.service.entity.SysScheduleTask;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;

/**
 * 抽象任务执行器
 * 实现一些通用的任务执行功能
 */
@Slf4j
public abstract class AbstractTaskExecutor implements TaskExecutor {

    @Override
    public final TaskResult execute(SysScheduleTask task) {
        LocalDateTime startTime = LocalDateTime.now();
        TaskResult result;

        try {
            // 执行具体的任务逻辑
            result = doExecute(task);
        } catch (Exception e) {
            // 捕获异常，记录日志
            log.error("Task execution failed: {}", task.getTaskCode(), e);
            LocalDateTime endTime = LocalDateTime.now();
            long duration = java.time.Duration.between(startTime, endTime).toMillis();
            result = TaskResult.failure("任务执行失败: " + e.getMessage(), startTime, endTime, duration, e);
        }

        return result;
    }

    /**
     * 具体的任务执行逻辑
     * @param task 任务信息
     * @return 任务执行结果
     */
    protected abstract TaskResult doExecute(SysScheduleTask task);

}
