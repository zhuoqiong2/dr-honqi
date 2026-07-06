package com.dr.driver.common.common.dto.response.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "等级RWB权益响应")
public class DriverLevelRwbBenefitResponse {

    @Schema(description = "等级（1-5）")
    private Integer level;

    @Schema(description = "等级名称")
    private String levelName;

    @Schema(description = "等级英文名")
    private String levelNameEn;

    @Schema(description = "RWB等级倍率")
    private BigDecimal levelMultiplier;

    @Schema(description = "里程RWB基础系数")
    private BigDecimal mileageRwbRate;

    @Schema(description = "RWB等级倍率说明")
    private String levelMultiplierDesc;

    @Schema(description = "里程RWB基础系数说明")
    private String mileageRwbRateDesc;
}
