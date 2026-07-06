package com.dr.driver.service.config;

import com.dr.driver.service.schedule.*;
import com.dr.driver.service.schedule.QuartzTaskScheduler;
import com.dr.driver.service.service.SysScheduleTaskErrorLogService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * 定时任务配置
 */
@Configuration
public class TaskConfig {

    private final TaskProperties taskProperties;

    public TaskConfig(TaskProperties taskProperties) {
        this.taskProperties = taskProperties;
    }

    /**
     * 任务调度器
     * @return 任务调度器
     */
    @Bean(destroyMethod = "stop")
    public TaskScheduler quartzTaskScheduler() {
        // 直接创建QuartzTaskScheduler实例，确保Spring能够正确管理其生命周期
        TaskScheduler scheduler = new QuartzTaskScheduler();
        scheduler.start();
        return scheduler;
    }

    /**
     * 任务执行线程池
     * @return 线程池
     */
    @Bean(destroyMethod = "shutdown")
    public ExecutorService taskExecutorService() {
        TaskProperties.ThreadPoolConfig threadPoolConfig = taskProperties.getThreadPool();
        return new ThreadPoolExecutor(
                threadPoolConfig.getCoreSize(),
                threadPoolConfig.getMaxSize(),
                threadPoolConfig.getKeepAliveSeconds(),
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(threadPoolConfig.getQueueCapacity()),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }

    /**
     * 任务异常处理器
     * @param errorLogService 任务错误日志服务
     * @param taskProperties 任务配置属性
     * @return 任务异常处理器
     */
    @Bean
    public TaskExceptionHandler taskExceptionHandler(SysScheduleTaskErrorLogService errorLogService, TaskProperties taskProperties) {
        return new DefaultTaskExceptionHandler(errorLogService, taskProperties);
    }

    /**
     * 任务执行监听器
     * @param taskMonitorService 任务监控服务
     * @return 任务执行监听器
     */
    @Bean
    public TaskExecutionListener taskExecutionListener(TaskMonitorService taskMonitorService) {
        return new DefaultTaskExecutionListener(taskMonitorService);
    }



}
