package com.dr.driver.common.common.dto.response.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Schema(description = "等级详情响应")
public class DriverLevelDetailResponse {

    @Schema(description = "等级（1-5）")
    private Integer level;

    @Schema(description = "等级名称")
    private String levelName;

    @Schema(description = "等级英文名")
    private String levelNameEn;

    @Schema(description = "等级图标")
    private String icon;

    @Schema(description = "累计里程要求(km)")
    private Integer cumulativeMileage;

    @Schema(description = "累计POS交易要求(HKD)")
    private BigDecimal cumulativePosAmount;

    @Schema(description = "最低质素评分要求")
    private Integer minQualityScore;

    @Schema(description = "月活跃班数要求")
    private Integer minMonthlyShifts;

    @Schema(description = "等级倍率")
    private BigDecimal levelMultiplier;

    @Schema(description = "里程RWB基础系数")
    private BigDecimal mileageRwbRate;

    @Schema(description = "充电折扣(%)")
    private Integer chargingDiscount;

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

    @Schema(description = "是否启用(0-否 1-是)")
    private Integer isActive;

    @Schema(description = "权益列表")
    private List<BenefitInfo> benefits;

    @Data
    @Schema(description = "权益信息")
    public static class BenefitInfo {

        @Schema(description = "权益名称")
        private String name;

        @Schema(description = "权益描述")
        private String description;
    }
}
