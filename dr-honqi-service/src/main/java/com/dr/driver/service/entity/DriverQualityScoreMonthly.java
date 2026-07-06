package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 司机月度素质评分表
 * 以每月为维度，记录司机每月的各项素质评分和基础分
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("driver_quality_score_monthly")
@Schema(description = "司机月度素质评分表")
public class DriverQualityScoreMonthly implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "评分月份，格式YYYYMM")
    private String scoreMonth;

    @Schema(description = "安全驾驶评分")
    private Integer safeDrivingScore;

    @Schema(description = "安全驾驶公里数")
    private Integer safeDrivingMileage;

    @Schema(description = "车厢环境评分")
    private Integer carEnvironmentScore;

    @Schema(description = "换电站使用评分")
    private Integer powerStationScore;

    @Schema(description = "出勤活跃度评分")
    private Integer attendanceActivityScore;

    @Schema(description = "总素质评分")
    private Integer totalScore;

    @Schema(description = "质素系数(90分以上1.2, 80分以上1.1, 其他1.0)")
    private BigDecimal qualityCoefficient;

    @Schema(description = "出勤班数")
    private Integer attendanceShifts;

    @Schema(description = "换电次数")
    private Integer swapCount;

    @Schema(description = "充电次数")
    private Integer chargeCount;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}