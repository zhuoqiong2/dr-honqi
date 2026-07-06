package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("achievement_progress")
@Schema(description = "成就进度表")
public class AchievementProgress implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "用户ID")
    private Long driverId;

    @Schema(description = "成就代码")
    private String achievementCode;

    @Schema(description = "当前进度值")
    private Integer currentValue;

    @Schema(description = "状态(0-进行中 1-已完成 2-已领取奖励)")
    private Integer status;

    @Schema(description = "完成时间")
    private LocalDateTime completedTime;

    @Schema(description = "领取奖励时间")
    private LocalDateTime claimTime;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
