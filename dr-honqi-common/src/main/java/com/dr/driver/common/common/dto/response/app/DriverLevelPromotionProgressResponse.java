package com.dr.driver.common.common.dto.response.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "等级晋升进度响应")
public class DriverLevelPromotionProgressResponse {

    @Schema(description = "当前等级")
    private Integer currentLevel;

    @Schema(description = "当前等级名称")
    private String currentLevelName;

    @Schema(description = "目标等级")
    private Integer targetLevel;

    @Schema(description = "目标等级名称")
    private String targetLevelName;

    @Schema(description = "累计里程(km)")
    private BigDecimal totalMileage;

    @Schema(description = "累计里程要求(km)")
    private Integer requiredMileage;

    @Schema(description = "累计里程是否达标")
    private Boolean mileagePass;

    @Schema(description = "累计POS交易额(HKD)")
    private BigDecimal totalPosAmount;

    @Schema(description = "累计POS要求(HKD)")
    private BigDecimal requiredPosAmount;

    @Schema(description = "累计POS是否达标")
    private Boolean posPass;

    @Schema(description = "当前质素评分")
    private Integer qualityScore;

    @Schema(description = "最低质素评分要求")
    private Integer requiredQualityScore;

    @Schema(description = "质素评分是否达标")
    private Boolean qualityScorePass;

    @Schema(description = "本月出勤班数")
    private Integer monthlyShifts;

    @Schema(description = "月出勤班数要求")
    private Integer requiredMonthlyShifts;

    @Schema(description = "出勤班数是否达标")
    private Boolean shiftsPass;

    @Schema(description = "是否满足所有晋升条件")
    private Boolean canPromote;

    @Schema(description = "提示信息")
    private String message;
}
