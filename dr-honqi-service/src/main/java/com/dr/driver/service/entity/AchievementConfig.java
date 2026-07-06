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
@TableName("achievement_config")
@Schema(description = "成就配置表")
public class AchievementConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    @Schema(description = "成就代码")
    private String achievementCode;

    @Schema(description = "成就名称")
    private String achievementName;

    @Schema(description = "分类（1-换电站 2-换电忠诚 3-里程 4-数码先锋）")
    private Integer category;

    @Schema(description = "目标值")
    private Integer targetValue;

    @Schema(description = "RWB奖励数量")
    private Integer rwbReward;

    @Schema(description = "计算类型: single-单月, consecutive-连续N月, annual-全年, daily-按天累计, unlimited-无限制")
    private String calcType;

    @Schema(description = "连续月数要求(连续类成就需要满足的月数)")
    private Integer requiredMonths;

    @Schema(description = "是否启用(0-否 1-是)")
    private Integer isActive;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}