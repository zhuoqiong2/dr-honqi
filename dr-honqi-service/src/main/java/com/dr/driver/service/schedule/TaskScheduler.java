package com.dr.driver.service.schedule;

import com.dr.driver.service.entity.SysScheduleTask;

import java.util.List;

/**
 * 任务调度器
 * 负责定时调度任务的执行
 */
public interface TaskScheduler {

    /**
     * 启动调度器
     */
    void start();

    /**
     * 停止调度器
     */
    void stop();

    /**
     * 调度单个任务
     * @param task 任务信息
     */
    void scheduleTask(SysScheduleTask task);

    /**
     * 调度多个任务
     * @param tasks 任务列表
     */
    void scheduleTasks(List<SysScheduleTask> tasks);

    /**
     * 取消任务调度
     * @param taskCode 任务编码
     */
    void unscheduleTask(String taskCode);

    /**
     * 重新调度任务
     * @param task 任务信息
     */
    void rescheduleTask(SysScheduleTask task);

    /**
     * 立即执行任务
     * @param task 任务信息
     */
    void executeTaskImmediately(SysScheduleTask task);

    /**
     * 范围执行任务
     * @param task 任务信息
     * @param startDate 开始日期（yyyy-MM-dd）
     * @param endDate 结束日期（yyyy-MM-dd）
     */
    void executeTaskRange(SysScheduleTask task, String startDate, String endDate);

}
