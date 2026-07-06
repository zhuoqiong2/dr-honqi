package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.io.Serializable;

/**
 * <p>
 * 定时任务异常日志表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-28
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("sys_schedule_task_error_log")
@Schema(description = "定时任务异常日志表")
public class SysScheduleTaskErrorLog implements Serializable {

    private static final long serialVersionUID=1L;

    @Schema(description = "日志主键ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "关联定时任务表ID")
    private Long taskId;

    @Schema(description = "任务编码（冗余存储，便于快速查询）")
    private String taskCode;

    @Schema(description = "任务执行时间")
    private LocalDateTime execTime;

    @Schema(description = "执行耗时（毫秒）")
    private Long execDuration;

    @Schema(description = "异常类型（如：NullPointerException）")
    private String errorType;

    @Schema(description = "异常简要信息")
    private String errorMsg;

    @Schema(description = "异常堆栈信息（完整报错轨迹）")
    private String errorStack;

    @Schema(description = "本次执行重试次数")
    private Integer retryCount;

    @Schema(description = "处理备注")
    private String handleRemark;

    @Schema(description = "日志创建时间")
    private LocalDateTime createTime;

}
