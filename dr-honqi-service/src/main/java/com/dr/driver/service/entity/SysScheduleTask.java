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
 * 定时任务表（精简版）
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-28
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("sys_schedule_task")
@Schema(description = "定时任务表（精简版）")
public class SysScheduleTask implements Serializable {

    private static final long serialVersionUID=1L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "任务名称")
    private String taskName;

    @Schema(description = "任务编码（唯一）")
    private String taskCode;

    @Schema(description = "Cron表达式")
    private String cronExpression;

    @Schema(description = "任务执行状态（关联字典表task_status_*）")
    private Integer taskStatus;

    @Schema(description = "任务启用状态（1-启用，0-禁用，关联字典表task_enable_*）")
    private Integer enableStatus;

    @Schema(description = "是否允许并发（0-否，1-是）")
    private Integer isConcurrent;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "任务入参（JSON格式）")
    private String taskParams;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

}
