package com.dr.driver.common.common.dto.response.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "等级维持条件响应")
public class DriverLevelPromotionConditionResponse {

    @Schema(description = "等级（1-5）")
    private Integer level;

    @Schema(description = "等级名称")
    private String levelName;

    @Schema(description = "维持月活跃班数")
    private Integer maintainMonthlyShifts;

    @Schema(description = "维持质素评分")
    private Integer maintainQualityScore;

    @Schema(description = "维持月度POS交易(HKD)")
    private BigDecimal maintainPosAmount;
}
