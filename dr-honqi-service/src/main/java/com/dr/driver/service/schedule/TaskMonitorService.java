package com.dr.driver.service.schedule;

import com.dr.driver.service.config.TaskProperties;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.entity.SysScheduleTaskErrorLog;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 任务监控服务
 * 用于监控任务执行状态和触发告警
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TaskMonitorService {

    private final TaskProperties taskProperties;

    /**
     * 任务执行状态映射
     */
    private final Map<String, TaskExecutionStatus> taskStatusMap = new ConcurrentHashMap<>();

    /**
     * 任务执行统计信息
     */
    private final Map<String, TaskExecutionStats> taskStatsMap = new ConcurrentHashMap<>();

    /**
     * 记录任务开始执行
     * @param task 任务信息
     */
    public void recordTaskStart(SysScheduleTask task) {
        String taskCode = task.getTaskCode();
        TaskExecutionStatus status = new TaskExecutionStatus();
        status.setTaskCode(taskCode);
        status.setStartTime(LocalDateTime.now());
        status.setStatus("RUNNING");
        taskStatusMap.put(taskCode, status);
        log.info("Task {} started", taskCode);
    }

    /**
     * 记录任务执行完成
     * @param task 任务信息
     * @param success 是否执行成功
     * @param duration 执行时长（毫秒）
     */
    public void recordTaskComplete(SysScheduleTask task, boolean success, long duration) {
        String taskCode = task.getTaskCode();
        TaskExecutionStatus status = taskStatusMap.get(taskCode);
        if (status != null) {
            status.setEndTime(LocalDateTime.now());
            status.setStatus(success ? "SUCCESS" : "FAILURE");
            status.setDuration(duration);
            taskStatusMap.put(taskCode, status);
        }

        // 更新任务执行统计信息
        TaskExecutionStats stats = taskStatsMap.computeIfAbsent(taskCode, k -> new TaskExecutionStats());
        stats.incrementTotalExecutions();
        if (success) {
            stats.incrementSuccessfulExecutions();
        } else {
            stats.incrementFailedExecutions();
        }
        stats.updateAverageDuration(duration);

        // 检查是否需要触发告警
        if (!success) {
            triggerAlert(task, "Task execution failed");
        }

        // 检查执行时长是否超过阈值
        if (duration > getTaskTimeoutThreshold(task)) {
            triggerAlert(task, "Task execution timeout");
        }

        log.info("Task {} completed, success: {}, duration: {}ms", taskCode, success, duration);
    }

    /**
     * 记录任务执行异常
     * @param task 任务信息
     * @param errorLog 错误日志
     */
    public void recordTaskError(SysScheduleTask task, SysScheduleTaskErrorLog errorLog) {
        String taskCode = task.getTaskCode();
        // 触发告警
        triggerAlert(task, "Task execution error: " + errorLog.getErrorMsg());
        log.error("Task {} execution error: {}", taskCode, errorLog.getErrorMsg());
    }

    /**
     * 触发告警
     * @param task 任务信息
     * @param message 告警消息
     */
    private void triggerAlert(SysScheduleTask task, String message) {
        // 检查告警开关是否开启
        if (!taskProperties.getMonitor().isAlertEnabled()) {
            log.debug("Alert is disabled, skipping alert for task {}: {}", task.getTaskCode(), message);
            return;
        }
        
        // 这里可以实现具体的告警逻辑，比如发送邮件、短信、推送通知等
        // 目前只是记录日志
        log.warn("ALERT: Task {} - {}", task.getTaskCode(), message);
        
        // 示例：可以集成告警系统，如Prometheus、Grafana、企业微信、钉钉等
        // sendEmailAlert(task, message);
        // sendDingTalkAlert(task, message);
    }

    /**
     * 获取任务超时阈值（毫秒）
     * @param task 任务信息
     * @return 超时阈值
     */
    private long getTaskTimeoutThreshold(SysScheduleTask task) {
        // 从配置中获取超时阈值
        return taskProperties.getMonitor().getTimeoutThreshold();
    }

    /**
     * 获取任务执行状态
     * @param taskCode 任务编码
     * @return 任务执行状态
     */
    public TaskExecutionStatus getTaskStatus(String taskCode) {
        return taskStatusMap.get(taskCode);
    }

    /**
     * 获取任务执行统计信息
     * @param taskCode 任务编码
     * @return 任务执行统计信息
     */
    public TaskExecutionStats getTaskStats(String taskCode) {
        return taskStatsMap.get(taskCode);
    }

    /**
     * 获取所有任务的执行统计信息
     * @return 所有任务的执行统计信息
     */
    public Map<String, TaskExecutionStats> getAllTaskStats() {
        return new HashMap<>(taskStatsMap);
    }

    /**
     * 任务执行状态
     */
    public static class TaskExecutionStatus {
        private String taskCode;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private String status;
        private long duration;

        // getters and setters
        public String getTaskCode() {
            return taskCode;
        }

        public void setTaskCode(String taskCode) {
            this.taskCode = taskCode;
        }

        public LocalDateTime getStartTime() {
            return startTime;
        }

        public void setStartTime(LocalDateTime startTime) {
            this.startTime = startTime;
        }

        public LocalDateTime getEndTime() {
            return endTime;
        }

        public void setEndTime(LocalDateTime endTime) {
            this.endTime = endTime;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public long getDuration() {
            return duration;
        }

        public void setDuration(long duration) {
            this.duration = duration;
        }
    }

    /**
     * 任务执行统计信息
     */
    public static class TaskExecutionStats {
        private long totalExecutions;
        private long successfulExecutions;
        private long failedExecutions;
        private double averageDuration;
        private long maxDuration;
        private long minDuration;
        private LocalDateTime lastExecutionTime;

        public TaskExecutionStats() {
            this.totalExecutions = 0;
            this.successfulExecutions = 0;
            this.failedExecutions = 0;
            this.averageDuration = 0;
            this.maxDuration = 0;
            this.minDuration = Long.MAX_VALUE;
            this.lastExecutionTime = LocalDateTime.now();
        }

        public void incrementTotalExecutions() {
            this.totalExecutions++;
            this.lastExecutionTime = LocalDateTime.now();
        }

        public void incrementSuccessfulExecutions() {
            this.successfulExecutions++;
        }

        public void incrementFailedExecutions() {
            this.failedExecutions++;
        }

        public void updateAverageDuration(long duration) {
            this.averageDuration = (this.averageDuration * (this.totalExecutions - 1) + duration) / this.totalExecutions;
            this.maxDuration = Math.max(this.maxDuration, duration);
            this.minDuration = Math.min(this.minDuration, duration);
        }

        // getters and setters
        public long getTotalExecutions() {
            return totalExecutions;
        }

        public long getSuccessfulExecutions() {
            return successfulExecutions;
        }

        public long getFailedExecutions() {
            return failedExecutions;
        }

        public double getAverageDuration() {
            return averageDuration;
        }

        public long getMaxDuration() {
            return maxDuration;
        }

        public long getMinDuration() {
            return minDuration == Long.MAX_VALUE ? 0 : minDuration;
        }

        public LocalDateTime getLastExecutionTime() {
            return lastExecutionTime;
        }
    }

}
