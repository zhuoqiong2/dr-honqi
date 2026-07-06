package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 素质评分综合表（用于前端展示）
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("driver_quality_score_summary")
@Schema(description = "素质评分综合表（用于前端展示）")
public class DriverQualityScoreSummary implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "司机姓名")
    private String driverName;

    @Schema(description = "司机电话")
    private String driverPhone;

    @Schema(description = "评分月份，格式YYYYMM")
    private String scoreMonth;

    @Schema(description = "计算日期，格式YYYY-MM-DD")
    private String calculateDate;

    @Schema(description = "安全驾驶评分")
    private Integer safeDrivingScore;

    @Schema(description = "车厢环境评分")
    private Integer carEnvironmentScore;

    @Schema(description = "换电站使用评分")
    private Integer powerStationScore;

    @Schema(description = "出勤活跃度评分")
    private Integer attendanceActivityScore;

    @Schema(description = "总质素评分")
    private BigDecimal totalQualityScore;

    @Schema(description = "质素系数")
    private BigDecimal qualityCoefficient;

    @Schema(description = "评分趋势：上升/下降/持平")
    private String scoreTrend;

    @Schema(description = "昨日总评分")
    private BigDecimal lastDayScore;

    @Schema(description = "出勤班数")
    private Integer attendanceShifts;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

}
