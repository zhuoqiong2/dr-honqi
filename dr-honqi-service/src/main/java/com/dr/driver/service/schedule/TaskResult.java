package com.dr.driver.service.schedule;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 任务执行结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskResult {

    /**
     * 执行状态：成功/失败
     */
    private boolean success;

    /**
     * 执行消息
     */
    private String message;

    /**
     * 执行开始时间
     */
    private LocalDateTime startTime;

    /**
     * 执行结束时间
     */
    private LocalDateTime endTime;

    /**
     * 执行耗时（毫秒）
     */
    private long duration;

    /**
     * 异常信息
     */
    private Throwable exception;

    /**
     * 创建成功的任务结果
     * @param message 执行消息
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param duration 耗时
     * @return 任务结果
     */
    public static TaskResult success(String message, LocalDateTime startTime, LocalDateTime endTime, long duration) {
        return new TaskResult(true, message, startTime, endTime, duration, null);
    }

    /**
     * 创建失败的任务结果
     * @param message 执行消息
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param duration 耗时
     * @param exception 异常信息
     * @return 任务结果
     */
    public static TaskResult failure(String message, LocalDateTime startTime, LocalDateTime endTime, long duration, Throwable exception) {
        return new TaskResult(false, message, startTime, endTime, duration, exception);
    }

}
