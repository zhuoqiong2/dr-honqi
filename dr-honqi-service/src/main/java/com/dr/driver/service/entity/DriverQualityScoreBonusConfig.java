package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("driver_quality_score_bonus_config")
@Schema(name = "DriverQualityScoreBonusConfig", description = "素质评分加分配置表")
public class DriverQualityScoreBonusConfig {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Integer id;

    @Schema(description = "维度名称")
    private String dimensionName;

    @Schema(description = "加分项名称")
    private String bonusItemName;

    @Schema(description = "每次加分值")
    private BigDecimal bonusScore;

    @Schema(description = "每月最高加分次数（0表示不限制）")
    private Integer maxBonusCount;

    @Schema(description = "每月最高加分上限（0表示不限制）")
    private BigDecimal maxBonusScore;

    @Schema(description = "触发条件表达式")
    private String conditionExpression;

    @Schema(description = "加分说明")
    private String bonusDescription;

    @Schema(description = "生效开始时间")
    private LocalDateTime effectiveStartTime;

    @Schema(description = "生效结束时间")
    private LocalDateTime effectiveEndTime;

    @Schema(description = "是否启用：0-禁用 1-启用")
    private Integer isActive;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
