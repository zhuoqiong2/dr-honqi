package com.dr.driver.common.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 月度素质评分表DTO（用于前端展示）
 */
@Data
@Schema(description = "月度素质评分表DTO")
public class DriverQualityScoreMonthlyDTO {

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "司机姓名")
    private String driverName;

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