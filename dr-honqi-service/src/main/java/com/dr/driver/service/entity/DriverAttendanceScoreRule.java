package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.io.Serializable;

/**
 * <p>
 * 出勤活跃度评分规则表
 * </p>
 *
 * @author system
 * @since 2026-02-06
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "出勤活跃度评分规则表")
public class DriverAttendanceScoreRule implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "规则主键ID，自增")
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    @Schema(description = "最小更数（包含）")
    private Integer minShifts;

    @Schema(description = "最大更数（不包含）")
    private Integer maxShifts;

    @Schema(description = "对应得分")
    private Integer score;

    @Schema(description = "规则优先级，数值越小优先级越高")
    private Integer priority;

    @Schema(description = "规则生效开始时间（支持未来时间）")
    private LocalDateTime effectiveStartTime;

    @Schema(description = "规则生效结束时间（NULL表示永久生效）")
    private LocalDateTime effectiveEndTime;

    @Schema(description = "该规则是否启用，1-是，0-否")
    private Integer isActive;

    @Schema(description = "规则描述")
    private String ruleDescription;

    @Schema(description = "配置创建时间")
    private LocalDateTime createTime;

    @Schema(description = "配置更新时间")
    private LocalDateTime updateTime;

}
