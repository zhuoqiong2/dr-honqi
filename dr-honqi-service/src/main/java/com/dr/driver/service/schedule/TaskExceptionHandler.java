package com.dr.driver.service.schedule;

import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.entity.SysScheduleTaskErrorLog;

/**
 * 任务异常处理器
 * 负责处理任务执行过程中的异常
 */
public interface TaskExceptionHandler {

    /**
     * 处理任务异常
     * @param task 任务信息
     * @param result 任务执行结果
     * @return 异常处理结果
     */
    boolean handleException(SysScheduleTask task, TaskResult result);

    /**
     * 记录异常日志
     * @param task 任务信息
     * @param result 任务执行结果
     * @return 异常日志对象
     */
    SysScheduleTaskErrorLog recordErrorLog(SysScheduleTask task, TaskResult result);

    /**
     * 重试任务
     * @param task 任务信息
     * @param retryCount 重试次数
     * @return 是否重试成功
     */
    boolean retryTask(SysScheduleTask task, int retryCount);

    /**
     * 重试任务
     * @param task 任务信息
     * @param retryCount 当前重试次数
     * @param maxRetryCount 最大重试次数
     * @return 是否重试成功
     */
    boolean retryTask(SysScheduleTask task, int retryCount, int maxRetryCount);

}
