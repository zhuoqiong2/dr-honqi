package com.dr.driver.service.schedule;

import com.dr.driver.service.entity.SysScheduleTask;
import lombok.extern.slf4j.Slf4j;
import org.quartz.*;
import org.quartz.impl.StdSchedulerFactory;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.quartz.JobBuilder.newJob;
import static org.quartz.TriggerBuilder.newTrigger;
import static org.quartz.CronScheduleBuilder.cronSchedule;
import static org.quartz.SimpleScheduleBuilder.simpleSchedule;

/**
 * 基于Quartz的任务调度器
 */
@Slf4j
public class QuartzTaskScheduler implements TaskScheduler {

    private Scheduler scheduler;
    private final Map<String, JobDetail> jobDetails = new ConcurrentHashMap<>();
    private final Map<String, Trigger> triggers = new ConcurrentHashMap<>();

    public QuartzTaskScheduler() {
        try {
            scheduler = StdSchedulerFactory.getDefaultScheduler();
        } catch (SchedulerException e) {
            log.error("创建调度器失败", e);
            throw new RuntimeException("Failed to create scheduler", e);
        }
    }

    @Override
    public void start() {
        try {
            scheduler.start();
            log.info("任务调度器已启动");
        } catch (SchedulerException e) {
            log.error("启动调度器失败", e);
            throw new RuntimeException("Failed to start scheduler", e);
        }
    }

    @Override
    public void stop() {
        try {
            scheduler.shutdown();
            log.info("任务调度器已停止");
        } catch (SchedulerException e) {
            log.error("停止调度器失败", e);
            throw new RuntimeException("Failed to stop scheduler", e);
        }
    }

    @Override
    public void scheduleTask(SysScheduleTask task) {
        try {
            // 检查任务是否启用
            if (task.getEnableStatus() != 1) {
                log.warn("Task {} is disabled, skipping scheduling", task.getTaskCode());
                return;
            }

            // 取消之前的调度
            unscheduleTask(task.getTaskCode());

            // 创建JobDetail
            JobDetail jobDetail = newJob(ScheduleJob.class)
                    .withIdentity(task.getTaskCode(), "schedule_group")
                    .build();

            // 设置任务数据
            Map<String, Object> jobData = new HashMap<>();
            jobData.put("task", task);
            jobDetail.getJobDataMap().putAll(jobData);

            // 创建CronTrigger
            Trigger trigger = newTrigger()
                    .withIdentity(task.getTaskCode(), "schedule_group")
                    .withSchedule(cronSchedule(task.getCronExpression()))
                    .build();

            // 调度任务
            scheduler.scheduleJob(jobDetail, trigger);

            // 保存任务信息
            jobDetails.put(task.getTaskCode(), jobDetail);
            triggers.put(task.getTaskCode(), trigger);

            log.info("Task {} scheduled successfully with cron expression: {}", task.getTaskCode(), task.getCronExpression());
        } catch (SchedulerException e) {
            log.error("Failed to schedule task: {}", task.getTaskCode(), e);
            throw new RuntimeException("Failed to schedule task", e);
        }
    }

    @Override
    public void scheduleTasks(List<SysScheduleTask> tasks) {
        for (SysScheduleTask task : tasks) {
            try {
                scheduleTask(task);
            } catch (Exception e) {
                log.error("Failed to schedule task: {}", task.getTaskCode(), e);
            }
        }
    }

    @Override
    public void unscheduleTask(String taskCode) {
        try {
            // 检查任务是否存在
            if (triggers.containsKey(taskCode)) {
                // 取消触发器
                scheduler.unscheduleJob(new TriggerKey(taskCode, "schedule_group"));
                // 删除任务
                scheduler.deleteJob(new JobKey(taskCode, "schedule_group"));
                // 清理缓存
                jobDetails.remove(taskCode);
                triggers.remove(taskCode);
                log.info("Task {} unscheduled successfully", taskCode);
            }
        } catch (SchedulerException e) {
            log.error("Failed to unschedule task: {}", taskCode, e);
        }
    }

    @Override
    public void rescheduleTask(SysScheduleTask task) {
        // 重新调度任务
        scheduleTask(task);
    }

    @Override
    public void executeTaskImmediately(SysScheduleTask task) {
        try {
            // 创建JobDetail，设置为非持久化，任务执行完成后自动清理
            JobDetail jobDetail = newJob(ScheduleJob.class)
                    .withIdentity(task.getTaskCode() + "_immediate", "immediate_group")
                    .storeDurably(false)
                    .build();

            // 设置任务数据 - 创建新的task对象副本，确保参数独立
            Map<String, Object> jobData = new HashMap<>();
            SysScheduleTask taskCopy = new SysScheduleTask();
            taskCopy.setId(task.getId());
            taskCopy.setTaskCode(task.getTaskCode());
            taskCopy.setTaskName(task.getTaskName());
            taskCopy.setTaskParams(task.getTaskParams());
            taskCopy.setCronExpression(task.getCronExpression());
            jobData.put("task", taskCopy);
            jobDetail.getJobDataMap().putAll(jobData);

            // 创建立即执行的一次性触发器
            Trigger trigger = newTrigger()
                    .withIdentity(task.getTaskCode() + "_immediate_trigger", "immediate_group")
                    .startNow()
                    .withSchedule(SimpleScheduleBuilder.simpleSchedule().withRepeatCount(0))
                    .build();

            // 立即执行任务
            scheduler.scheduleJob(jobDetail, trigger);
            log.info("Task {} executed immediately", task.getTaskCode());
        } catch (SchedulerException e) {
            log.error("Failed to execute task immediately: {}", task.getTaskCode(), e);
            throw new RuntimeException("Failed to execute task immediately", e);
        }
    }

    @Override
    public void executeTaskRange(SysScheduleTask task, String startDate, String endDate) {
        try {
            // 解析日期
            java.time.LocalDate start = java.time.LocalDate.parse(startDate, java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            java.time.LocalDate end = java.time.LocalDate.parse(endDate, java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));

            log.info("Task {} executing range: {} to {}", task.getTaskCode(), startDate, endDate);

            // 遍历日期范围，逐天执行
            java.time.LocalDate current = start;
            while (!current.isAfter(end)) {
                // 设置当天的日期参数（JSON格式），保留原有的参数
                String dateStr = current.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                String existingParams = task.getTaskParams();
                String jsonParams;
                if (existingParams != null && (existingParams.contains("driverIds") || existingParams.contains("startTime") || existingParams.contains("endTime"))) {
                    // 保留原有参数（driverIds/startTime/endTime）
                    jsonParams = existingParams;
                    // 替换startTime日期
                    if (jsonParams.contains("\"startTime\"")) {
                        int startIdx = jsonParams.indexOf("\"startTime\":\"");
                        if (startIdx >= 0) {
                            // find the closing quote
                            int endQuoteIdx = jsonParams.indexOf("\"", startIdx + 12);
                            if (endQuoteIdx > startIdx + 12) {
                                jsonParams = jsonParams.substring(0, startIdx + 12) + dateStr + jsonParams.substring(endQuoteIdx);
                            }
                        }
                    }
                    // 替换endTime日期（如果存在）
                    if (jsonParams.contains("\"endTime\"")) {
                        int startIdx = jsonParams.indexOf("\"endTime\":\"");
                        if (startIdx >= 0) {
                            int endQuoteIdx = jsonParams.indexOf("\"", startIdx + 11);
                            if (endQuoteIdx > startIdx + 11) {
                                jsonParams = jsonParams.substring(0, startIdx + 11) + dateStr + jsonParams.substring(endQuoteIdx);
                            }
                        }
                    }
                } else {
                    jsonParams = "{\"startTime\":\"" + dateStr + "\"}";
                }
                task.setTaskParams(jsonParams);
                log.info("日期 {} 的任务参数: {}", dateStr, jsonParams);

                // 创建JobDetail
                JobDetail jobDetail = newJob(ScheduleJob.class)
                        .withIdentity(task.getTaskCode() + "_range_" + current, "range_group")
                        .storeDurably(false)
                        .build();

                // 设置任务数据 - 创建新的task对象副本，确保每个job有独立的参数
                Map<String, Object> jobData = new HashMap<>();
                SysScheduleTask taskCopy = new SysScheduleTask();
                taskCopy.setId(task.getId());
                taskCopy.setTaskCode(task.getTaskCode());
                taskCopy.setTaskName(task.getTaskName());
                taskCopy.setTaskParams(task.getTaskParams());
                taskCopy.setCronExpression(task.getCronExpression());
                jobData.put("task", taskCopy);
                jobDetail.getJobDataMap().putAll(jobData);

                // 创建立即执行的一次性触发器
                Trigger trigger = newTrigger()
                        .withIdentity(task.getTaskCode() + "_range_trigger_" + current, "range_group")
                        .startNow()
                        .withSchedule(SimpleScheduleBuilder.simpleSchedule().withRepeatCount(0))
                        .build();

                // 执行任务
                scheduler.scheduleJob(jobDetail, trigger);
                log.info("Task {} scheduled for date: {}", task.getTaskCode(), current);

                current = current.plusDays(1);
            }
            long daysBetween = java.time.temporal.ChronoUnit.DAYS.between(start, end);
            log.info("Task {} range execution scheduled: {} days", task.getTaskCode(), daysBetween);
        } catch (Exception e) {
            log.error("Failed to execute task range: {} to {}: {}", startDate, endDate, e.getMessage());
            throw new RuntimeException("Failed to execute task range: " + e.getMessage(), e);
        }
    }

    /**
     * Quartz Job实现
     */
    public static class ScheduleJob implements Job {

        @Override
        public void execute(JobExecutionContext context) throws JobExecutionException {
            // 获取任务信息
            SysScheduleTask task = (SysScheduleTask) context.getJobDetail().getJobDataMap().get("task");
            log.info("Executing task: {}", task.getTaskCode());

            // 执行任务
            TaskExecutor executor = TaskExecutorFactory.getExecutor(task.getTaskCode());
            if (executor == null) {
                executor = TaskExecutorFactory.getDefaultExecutor();
            }

            try {
                TaskResult result = executor.execute(task);
                log.info("Task {} executed with result: {}", task.getTaskCode(), result.isSuccess() ? "SUCCESS" : "FAILURE");
                // 保存任务错误日志
                TaskExecutorFactory.saveTaskErrorLog(task, result);
            } catch (Exception e) {
                log.error("Task {} execution failed: {}", task.getTaskCode(), e.getMessage(), e);
                // 创建任务失败结果并保存错误日志
                TaskResult result = TaskResult.failure("Task execution failed: " + e.getMessage(), null, null, 0, e);
                TaskExecutorFactory.saveTaskErrorLog(task, result);
            }
        }

    }

}
