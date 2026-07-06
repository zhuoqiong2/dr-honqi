package com.dr.driver.service.schedule;

import com.dr.driver.service.entity.SysScheduleTask;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 高性能任务执行器
 * 提高任务执行的性能
 */
@Slf4j
public class HighPerformanceTaskExecutor extends TaskExecutorDecorator {

    private final ExecutorService executorService;
    private final AtomicInteger activeTasks = new AtomicInteger(0);

    /**
     * 构造函数
     * @param delegate 被装饰的任务执行器
     * @param corePoolSize 核心线程池大小
     * @param maxPoolSize 最大线程池大小
     */
    public HighPerformanceTaskExecutor(TaskExecutor delegate, int corePoolSize, int maxPoolSize) {
        super(delegate);
        this.executorService = new ThreadPoolExecutor(
                corePoolSize,
                maxPoolSize,
                60L,
                TimeUnit.SECONDS,
                new SynchronousQueue<>(),
                new ThreadFactory() {
                    private final AtomicInteger threadNumber = new AtomicInteger(1);
                    
                    @Override
                    public Thread newThread(Runnable r) {
                        Thread t = new Thread(r, "task-executor-" + threadNumber.getAndIncrement());
                        if (t.isDaemon()) {
                            t.setDaemon(false);
                        }
                        if (t.getPriority() != Thread.NORM_PRIORITY) {
                            t.setPriority(Thread.NORM_PRIORITY);
                        }
                        return t;
                    }
                },
                new ThreadPoolExecutor.AbortPolicy()
        );
    }

    @Override
    public TaskResult execute(SysScheduleTask task) {
        LocalDateTime startTime = LocalDateTime.now();
        activeTasks.incrementAndGet();

        try {
            // 使用线程池执行任务
            CompletableFuture<TaskResult> future = CompletableFuture.supplyAsync(
                    () -> delegate.execute(task),
                    executorService
            );

            // 等待任务执行完成，设置超时时间
            TaskResult result = future.get(60, TimeUnit.SECONDS);
            LocalDateTime endTime = LocalDateTime.now();
            long duration = java.time.Duration.between(startTime, endTime).toMillis();
            
            log.info("High performance task executed: {}, duration: {}ms, active tasks: {}", 
                    task.getTaskCode(), duration, activeTasks.get());
            
            return result;
        } catch (TimeoutException e) {
            log.error("Task execution timeout: {}", task.getTaskCode());
            return TaskResult.failure(
                    "任务执行超时",
                    startTime,
                    LocalDateTime.now(),
                    java.time.Duration.between(startTime, LocalDateTime.now()).toMillis(),
                    e
            );
        } catch (Exception e) {
            log.error("High performance task execution failed: {}", task.getTaskCode(), e);
            return TaskResult.failure(
                    "高性能任务执行失败: " + e.getMessage(),
                    startTime,
                    LocalDateTime.now(),
                    java.time.Duration.between(startTime, LocalDateTime.now()).toMillis(),
                    e
            );
        } finally {
            activeTasks.decrementAndGet();
        }
    }

    /**
     * 获取活跃任务数
     * @return 活跃任务数
     */
    public int getActiveTasks() {
        return activeTasks.get();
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
