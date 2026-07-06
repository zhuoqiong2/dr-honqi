package com.dr.driver.service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import com.dr.driver.service.entity.DriverQualityScoreSummary;

import java.math.BigDecimal;

/**
 * 素质评分综合表DTO（用于前端展示）
 */
@Data
@Schema(description = "素质评分综合表DTO")
public class DriverQualityScoreSummaryDTO {

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "司机姓名")
    private String driverName;

    @Schema(description = "司机电话")
    private String driverPhone;

    @Schema(description = "评分月份，格式YYYYMM")
    private String scoreMonth;

    @Schema(description = "计算日期，格式yyyy-MM-dd")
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

    @Schema(description = "出勤次数")
    private Integer attendanceShifts;

    @Schema(description = "换电次数")
    private Integer powerSwapCount;

    @Schema(description = "充电次数")
    private Integer chargingCount;

    @Schema(description = "当日里程")
    private BigDecimal totalMileage;

    @Schema(description = "当日POS交易额")
    private BigDecimal totalPosAmount;

    @Schema(description = "当日现金金额")
    private BigDecimal totalCashAmount;

    /**
     * 从实体转换为DTO
     */
    public static DriverQualityScoreSummaryDTO fromEntity(DriverQualityScoreSummary entity) {
        if (entity == null) {
            return null;
        }
        DriverQualityScoreSummaryDTO dto = new DriverQualityScoreSummaryDTO();
        dto.setId(entity.getId());
        dto.setDriverId(entity.getDriverId());
        dto.setDriverName(entity.getDriverName());
        dto.setDriverPhone(entity.getDriverPhone());
        dto.setScoreMonth(entity.getScoreMonth());
        dto.setCalculateDate(entity.getCalculateDate());
        dto.setSafeDrivingScore(entity.getSafeDrivingScore());
        dto.setCarEnvironmentScore(entity.getCarEnvironmentScore());
        dto.setPowerStationScore(entity.getPowerStationScore());
        dto.setAttendanceActivityScore(entity.getAttendanceActivityScore());
        dto.setTotalQualityScore(entity.getTotalQualityScore());
        dto.setQualityCoefficient(entity.getQualityCoefficient());
        dto.setScoreTrend(entity.getScoreTrend());
        dto.setLastDayScore(entity.getLastDayScore());
        dto.setAttendanceShifts(entity.getAttendanceShifts());
        return dto;
    }

}
