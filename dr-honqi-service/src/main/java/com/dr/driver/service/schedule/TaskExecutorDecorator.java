package com.dr.driver.service.schedule;

import com.dr.driver.service.entity.SysScheduleTask;

/**
 * 任务执行器装饰器
 * 装饰器模式，用于增强任务执行器的功能
 */
public abstract class TaskExecutorDecorator implements TaskExecutor {

    protected final TaskExecutor delegate;

    public TaskExecutorDecorator(TaskExecutor delegate) {
        this.delegate = delegate;
    }

    @Override
    public TaskResult execute(SysScheduleTask task) {
        return delegate.execute(task);
    }

    @Override
    public String getTaskType() {
        return delegate.getTaskType();
    }

}
