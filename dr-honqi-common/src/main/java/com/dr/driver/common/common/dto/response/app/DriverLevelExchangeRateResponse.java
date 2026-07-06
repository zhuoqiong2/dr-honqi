package com.dr.driver.common.common.dto.response.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "等级RWB兑换汇率响应")
public class DriverLevelExchangeRateResponse {

    @Schema(description = "等级（1-5）")
    private Integer level;

    @Schema(description = "等级名称")
    private String levelName;

    @Schema(description = "等级英文名")
    private String levelNameEn;

    @Schema(description = "RWB兑换汇率（RWB/度）")
    private BigDecimal exchangeRate;

    @Schema(description = "RWB兑换月度上限(RWB)")
    private Integer monthlyExchangeLimit;

    @Schema(description = "兑换费率百分比")
    private Integer exchangeRatePercent;

    @Schema(description = "说明")
    private String description;
}
