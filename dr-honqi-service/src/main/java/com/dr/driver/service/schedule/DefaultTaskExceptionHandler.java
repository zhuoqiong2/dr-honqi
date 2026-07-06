package com.dr.driver.service.schedule;

import com.dr.driver.service.config.TaskProperties;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.entity.SysScheduleTaskErrorLog;
import com.dr.driver.service.service.SysScheduleTaskErrorLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;

/**
 * 默认任务异常处理器
 */
@Slf4j
@RequiredArgsConstructor
public class DefaultTaskExceptionHandler implements TaskExceptionHandler {

    private final SysScheduleTaskErrorLogService errorLogService;
    private final TaskProperties taskProperties;

    @Override
    public boolean handleException(SysScheduleTask task, TaskResult result) {
        try {
            // 记录异常日志
            SysScheduleTaskErrorLog errorLog = recordErrorLog(task, result);
            if (errorLog != null) {
                errorLogService.save(errorLog);
                log.info("Error log recorded for task: {}", task.getTaskCode());
            }

            // 检查是否需要重试
            if (result.getException() != null) {
                // 从配置中获取重试次数
                int defaultRetryCount = taskProperties.getRetry().getDefaultCount();
                int maxRetryCount = taskProperties.getRetry().getMaxCount();
                return retryTask(task, defaultRetryCount, maxRetryCount);
            }

            return true;
        } catch (Exception e) {
            log.error("Failed to handle task exception: {}", task.getTaskCode(), e);
            return false;
        }
    }

    @Override
    public SysScheduleTaskErrorLog recordErrorLog(SysScheduleTask task, TaskResult result) {
        if (result.getException() == null) {
            return null;
        }

        SysScheduleTaskErrorLog errorLog = new SysScheduleTaskErrorLog();
        errorLog.setTaskId(task.getId());
        errorLog.setTaskCode(task.getTaskCode());
        errorLog.setExecTime(result.getStartTime());
        errorLog.setExecDuration(result.getDuration());
        errorLog.setErrorType(result.getException().getClass().getName());
        errorLog.setErrorMsg(result.getException().getMessage());
        errorLog.setErrorStack(getExceptionStackTrace(result.getException()));
        errorLog.setRetryCount(0);
        errorLog.setHandleRemark("");
        errorLog.setCreateTime(LocalDateTime.now());

        return errorLog;
    }

    @Override
    public boolean retryTask(SysScheduleTask task, int retryCount) {
        // 默认最多重试3次
        return retryTask(task, retryCount, 3);
    }

    /**
     * 重试任务
     * @param task 任务信息
     * @param retryCount 当前重试次数
     * @param maxRetryCount 最大重试次数
     * @return 是否重试成功
     */
    public boolean retryTask(SysScheduleTask task, int retryCount, int maxRetryCount) {
        try {
            // 检查是否超过最大重试次数
            if (retryCount > maxRetryCount) {
                log.warn("Task {} has reached maximum retry count: {}", task.getTaskCode(), maxRetryCount);
                return false;
            }
            
            // 立即执行任务
            TaskScheduler scheduler = TaskSchedulerFactory.getScheduler();
            scheduler.executeTaskImmediately(task);
            log.info("Task {} retried successfully, retry count: {}", task.getTaskCode(), retryCount);
            return true;
        } catch (Exception e) {
            log.error("Failed to retry task: {}", task.getTaskCode(), e);
            return false;
        }
    }

    /**
     * 获取异常堆栈信息
     * @param throwable 异常对象
     * @return 堆栈信息字符串
     */
    private String getExceptionStackTrace(Throwable throwable) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        throwable.printStackTrace(pw);
        return sw.toString();
    }

}
