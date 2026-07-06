package com.dr.driver.service.schedule;

import com.dr.driver.service.entity.SysScheduleTask;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * 高容错任务执行器
 * 提高任务执行的容错性
 */
@Slf4j
public class FaultTolerantTaskExecutor extends TaskExecutorDecorator {

    private final int maxRetryCount;
    private final long retryDelayMs;

    /**
     * 构造函数
     * @param delegate 被装饰的任务执行器
     * @param maxRetryCount 最大重试次数
     * @param retryDelayMs 重试延迟时间（毫秒）
     */
    public FaultTolerantTaskExecutor(TaskExecutor delegate, int maxRetryCount, long retryDelayMs) {
        super(delegate);
        this.maxRetryCount = maxRetryCount;
        this.retryDelayMs = retryDelayMs;
    }

    @Override
    public TaskResult execute(SysScheduleTask task) {
        TaskResult result = null;
        int retryCount = 0;

        while (retryCount <= maxRetryCount) {
            try {
                LocalDateTime startTime = LocalDateTime.now();
                result = delegate.execute(task);
                
                if (result.isSuccess()) {
                    // 任务执行成功
                    log.info("Task executed successfully after {} retries: {}", retryCount, task.getTaskCode());
                    return result;
                } else {
                    // 任务执行失败，检查是否需要重试
                    if (retryCount < maxRetryCount) {
                        // 等待一段时间后重试
                        log.warn("Task execution failed, retrying ({}/{}): {}", 
                                retryCount + 1, maxRetryCount, task.getTaskCode());
                        Thread.sleep(retryDelayMs);
                        retryCount++;
                    } else {
                        // 达到最大重试次数
                        log.error("Task execution failed after {} retries: {}", maxRetryCount, task.getTaskCode());
                        return result;
                    }
                }
            } catch (InterruptedException e) {
                log.error("Task execution interrupted: {}", task.getTaskCode());
                Thread.currentThread().interrupt();
                return TaskResult.failure(
                        "任务执行被中断",
                        LocalDateTime.now(),
                        LocalDateTime.now(),
                        0,
                        e
                );
            } catch (Exception e) {
                // 捕获未预期的异常
                log.error("Unexpected exception during task execution: {}", task.getTaskCode(), e);
                if (retryCount < maxRetryCount) {
                    // 等待一段时间后重试
                    log.warn("Unexpected exception, retrying ({}/{}): {}", 
                            retryCount + 1, maxRetryCount, task.getTaskCode());
                    try {
                        Thread.sleep(retryDelayMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                    retryCount++;
                } else {
                    // 达到最大重试次数
                    log.error("Task execution failed with unexpected exception after {} retries: {}", 
                            maxRetryCount, task.getTaskCode());
                    return TaskResult.failure(
                            "任务执行失败: " + e.getMessage(),
                            LocalDateTime.now(),
                            LocalDateTime.now(),
                            0,
                            e
                    );
                }
            }
        }

        // 如果所有重试都失败，返回最后一次的结果
        return result;
    }

}
