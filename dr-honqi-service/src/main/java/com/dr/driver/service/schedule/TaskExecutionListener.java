package com.dr.driver.service.schedule;

import com.dr.driver.service.entity.SysScheduleTask;

/**
 * 任务执行监听器
 * 用于监听任务执行的各个阶段
 */
public interface TaskExecutionListener {

    /**
     * 任务执行前
     * @param task 任务信息
     */
    void beforeExecution(SysScheduleTask task);

    /**
     * 任务执行后
     * @param task 任务信息
     * @param result 任务执行结果
     */
    void afterExecution(SysScheduleTask task, TaskResult result);

    /**
     * 任务执行异常
     * @param task 任务信息
     * @param result 任务执行结果
     */
    void onException(SysScheduleTask task, TaskResult result);

}
