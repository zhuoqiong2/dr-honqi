package com.dr.driver.service.schedule;

import com.dr.driver.service.entity.SysScheduleTask;

/**
 * 任务执行器接口
 * 定义任务执行的核心方法
 */
public interface TaskExecutor {

    /**
     * 执行任务
     * @param task 任务信息
     * @return 任务执行结果
     */
    TaskResult execute(SysScheduleTask task);

    /**
     * 获取任务类型
     * @return 任务类型
     */
    String getTaskType();

}
