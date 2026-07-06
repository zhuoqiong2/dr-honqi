package com.dr.driver.service.schedule;

import com.dr.driver.service.entity.SysScheduleTask;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.*;

/**
 * 并发任务执行器
 * 支持并发执行任务
 */
@Slf4j
public class ConcurrentTaskExecutor extends TaskExecutorDecorator {

    private final ExecutorService executorService;

    /**
     * 构造函数
     * @param delegate 被装饰的任务执行器
     * @param threadPoolSize 线程池大小
     */
    public ConcurrentTaskExecutor(TaskExecutor delegate, int threadPoolSize) {
        super(delegate);
        this.executorService = new ThreadPoolExecutor(
                threadPoolSize,
                threadPoolSize * 2,
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(1000),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }

    @Override
    public TaskResult execute(SysScheduleTask task) {
        // 检查任务是否允许并发执行
        if (task.getIsConcurrent() != 1) {
            // 不允许并发，直接执行
            return delegate.execute(task);
        }

        // 并发执行任务
        CompletableFuture<TaskResult> future = CompletableFuture.supplyAsync(
                () -> delegate.execute(task),
                executorService
        );

        try {
            // 等待任务执行完成
            return future.get();
        } catch (InterruptedException | ExecutionException e) {
            log.error("Concurrent task execution failed: {}", task.getTaskCode(), e);
            return TaskResult.failure(
                    "并发执行任务失败: " + e.getMessage(),
                    null,
                    null,
                    0,
                    e
            );
        }
    }

    /**
     * 关闭线程池
     */
    public void shutdown() {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(60, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

}
