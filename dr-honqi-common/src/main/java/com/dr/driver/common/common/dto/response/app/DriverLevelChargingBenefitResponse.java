package com.dr.driver.common.common.dto.response.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "等级充电权益响应")
public class DriverLevelChargingBenefitResponse {

    @Schema(description = "等级（1-5）")
    private Integer level;

    @Schema(description = "等级名称")
    private String levelName;

    @Schema(description = "等级英文名")
    private String levelNameEn;

    @Schema(description = "充电折扣(%)")
    private Integer chargingDiscount;

    @Schema(description = "RWB兑换汇率（RWB/度）")
    private BigDecimal exchangeRate;

    @Schema(description = "RWB兑换月度上限(RWB)")
    private Integer monthlyExchangeLimit;

    @Schema(description = "每日免费电度(度)")
    private Integer freeElectricLimit;

    @Schema(description = "充电费率优惠说明")
    private String chargingDiscountDesc;

    @Schema(description = "RWB兑换说明")
    private String exchangeRateDesc;

    @Schema(description = "免费电度说明")
    private String freeElectricDesc;
}
