package com.dr.driver.service.schedule;

/**
 * 任务调度器工厂
 * 用于创建和管理任务调度器实例
 */
public class TaskSchedulerFactory {

    private static volatile TaskScheduler scheduler;

    /**
     * 获取任务调度器实例（单例模式）
     * @return 任务调度器实例
     */
    public static TaskScheduler getScheduler() {
        if (scheduler == null) {
            synchronized (TaskSchedulerFactory.class) {
                if (scheduler == null) {
                    // 创建基于Quartz的任务调度器
                    scheduler = new QuartzTaskScheduler();
                }
            }
        }
        return scheduler;
    }

    /**
     * 重置任务调度器实例
     * @return 新的任务调度器实例
     */
    public static TaskScheduler resetScheduler() {
        synchronized (TaskSchedulerFactory.class) {
            if (scheduler != null) {
                scheduler.stop();
            }
            scheduler = new QuartzTaskScheduler();
            return scheduler;
        }
    }

}
