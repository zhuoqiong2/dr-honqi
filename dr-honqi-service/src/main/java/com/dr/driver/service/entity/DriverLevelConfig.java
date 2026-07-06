package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 司机等级配置表
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("driver_level_config")
@Schema(description = "司机等级配置表")
public class DriverLevelConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "等级配置ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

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

    @Schema(description = "是否启用(0-否 1-是)")
    private Integer isActive;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
