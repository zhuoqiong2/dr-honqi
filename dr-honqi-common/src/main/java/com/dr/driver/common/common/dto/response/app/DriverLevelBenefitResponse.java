package com.dr.driver.common.common.dto.response.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "等级权益响应")
public class DriverLevelBenefitResponse {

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

    @Schema(description = "充电折扣(%)")
    private Integer chargingDiscount;

    @Schema(description = "RWB兑换汇率（RWB/度）")
    private BigDecimal exchangeRate;

    @Schema(description = "RWB兑换月度上限(RWB)")
    private Integer monthlyExchangeLimit;

    @Schema(description = "每日免费电度(度)")
    private Integer freeElectricLimit;

    @Schema(description = "专属客服(0-否 1-是)")
    private Integer hasExclusiveService;

    @Schema(description = "实体徽章(0-否 1-是)")
    private Integer hasBadge;

    @Schema(description = "年度活动(0-否 1-是)")
    private Integer hasAnnualEvent;

    @Schema(description = "RWA转换资格(0-否 1-是)")
    private Integer hasRwaQualification;

    @Schema(description = "VIP席位(0-否 1-是)")
    private Integer hasVipSeat;
}
