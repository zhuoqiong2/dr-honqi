package com.dr.driver.service.schedule;

import com.dr.driver.service.entity.SysScheduleTask;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;

/**
 * 测试任务执行器
 * 用于测试定时任务功能
 */
@Slf4j
public class TestTaskExecutor extends AbstractTaskExecutor {

    @Override
    protected TaskResult doExecute(SysScheduleTask task) {
        LocalDateTime startTime = LocalDateTime.now();
        
        try {
            // 模拟任务执行
            log.info("Executing test task: {}", task.getTaskCode());
            
            // 模拟任务执行时间
            Thread.sleep(1000);
            
            // 模拟任务执行成功
            log.info("Test task executed successfully: {}", task.getTaskCode());
            
            LocalDateTime endTime = LocalDateTime.now();
            long duration = java.time.Duration.between(startTime, endTime).toMillis();
            
            return TaskResult.success(
                    "Test task executed successfully",
                    startTime,
                    endTime,
                    duration
            );
        } catch (InterruptedException e) {
            log.error("Test task interrupted: {}", task.getTaskCode());
            Thread.currentThread().interrupt();
            
            LocalDateTime endTime = LocalDateTime.now();
            long duration = java.time.Duration.between(startTime, endTime).toMillis();
            
            return TaskResult.failure(
                    "Test task interrupted",
                    startTime,
                    endTime,
                    duration,
                    e
            );
        } catch (Exception e) {
            log.error("Test task failed: {}", task.getTaskCode(), e);
            
            LocalDateTime endTime = LocalDateTime.now();
            long duration = java.time.Duration.between(startTime, endTime).toMillis();
            
            return TaskResult.failure(
                    "Test task failed: " + e.getMessage(),
                    startTime,
                    endTime,
                    duration,
                    e
            );
        }
    }

    @Override
    public String getTaskType() {
        return "test";
    }

}
