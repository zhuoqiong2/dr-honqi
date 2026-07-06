package com.dr.driver.service.schedule;

import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.entity.SysScheduleTaskErrorLog;
import com.dr.driver.service.service.TaskService;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 任务执行器工厂
 * 用于根据任务类型创建不同的任务执行器
 */
public class TaskExecutorFactory {

    /**
     * 任务执行器映射
     */
    private static final Map<String, TaskExecutor> executorMap = new ConcurrentHashMap<>();

    /**
     * 任务服务实例
     */
    private static TaskService taskService;

    /**
     * 设置任务服务实例
     * @param service 任务服务实例
     */
    public static void setTaskService(TaskService service) {
        taskService = service;
    }

    /**
     * 注册任务执行器
     * @param taskType 任务类型
     * @param executor 任务执行器
     */
    public static void registerExecutor(String taskType, TaskExecutor executor) {
        executorMap.put(taskType, executor);
    }

    /**
     * 根据任务类型获取任务执行器
     * @param taskType 任务类型
     * @return 任务执行器
     */
    public static TaskExecutor getExecutor(String taskType) {
        return executorMap.get(taskType);
    }

    /**
     * 获取默认任务执行器
     * @return 默认任务执行器
     */
    public static TaskExecutor getDefaultExecutor() {
        return new DefaultTaskExecutor();
    }

    /**
     * 保存任务错误日志
     * @param task 任务信息
     * @param result 任务执行结果
     */
    public static void saveTaskErrorLog(SysScheduleTask task, TaskResult result) {
        if (taskService != null && !result.isSuccess()) {
            SysScheduleTaskErrorLog errorLog = new SysScheduleTaskErrorLog();
            errorLog.setTaskId(task.getId());
            errorLog.setTaskCode(task.getTaskCode());
            errorLog.setExecTime(java.time.LocalDateTime.now());
            errorLog.setExecDuration(result.getDuration());
            errorLog.setErrorMsg(result.getMessage());
            if (result.getException() != null) {
                errorLog.setErrorType(result.getException().getClass().getName());
                // 获取异常堆栈信息
                java.io.StringWriter sw = new java.io.StringWriter();
                java.io.PrintWriter pw = new java.io.PrintWriter(sw);
                result.getException().printStackTrace(pw);
                errorLog.setErrorStack(sw.toString());
            }
            errorLog.setRetryCount(0);
            errorLog.setCreateTime(java.time.LocalDateTime.now());
            taskService.saveTaskErrorLog(errorLog);
        }
    }

    /**
     * 默认任务执行器
     */
    private static class DefaultTaskExecutor implements TaskExecutor {

        @Override
        public TaskResult execute(SysScheduleTask task) {
            // 默认任务执行逻辑
            return TaskResult.success("默认任务执行成功", null, null, 0);
        }

        @Override
        public String getTaskType() {
            return "default";
        }

    }

}
