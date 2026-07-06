package com.dr.driver.common.common.dto.response.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class DriverMonthlyStatsResponse {

    @Schema(description = "统计月份 (YYYY-MM)")
    private String statMonth;

    @Schema(description = "总POS交易金额")
    private BigDecimal totalPosAmount;

    @Schema(description = "总行驶里程")
    private String totalMileage;

    @Schema(description = "总出勤次数")
    private String totalWorkCount;

    @Schema(description = "平均素质评分")
    private String avgQualityScore;
}
