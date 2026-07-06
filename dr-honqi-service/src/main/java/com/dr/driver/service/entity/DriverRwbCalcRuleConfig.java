package com.dr.driver.service.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * RWB计算规则配置表（支持多规则同时间生效）
 * </p>
 *
 * @author system
 * @since 2026-02-06
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "RWB计算规则配置表")
public class DriverRwbCalcRuleConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "RWB规则主键ID，自增")
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    @Schema(description = "规则名称，如：2026基础RWB规则、节假日RWB加成规则")
    private String ruleName;

    @Schema(description = "单量基础单价（元/单）")
    private BigDecimal baseOrderPrice;

    @Schema(description = "出车时长基础单价（元/小时）")
    private BigDecimal baseHourPrice;

    @Schema(description = "质素系数下限，关联司机月度素质评分表")
    private BigDecimal qualityCoeffMin;

    @Schema(description = "质素系数上限，关联司机月度素质评分表")
    private BigDecimal qualityCoeffMax;

    @Schema(description = "是否启用质素系数加成：1-是 0-否")
    private Integer isCoeffAdd;

    @Schema(description = "扣减规则，如：一般违章扣50元/次|旷工扣200元/天")
    private String deductRule;

    @Schema(description = "单位里程RWB")
    private BigDecimal mileageRwbRate;

    @Schema(description = "交易返佣比例")
    private BigDecimal posCommissionRate;

    @Schema(description = "单次换电奖励RWB")
    private Integer batterySwapReward;

    @Schema(description = "RWB兑换门槛，最少多少RWB可兑换")
    private Integer rwbExchangeMin;

    @Schema(description = "规则生效开始时间（支持未来时间）")
    private LocalDateTime effectiveStartTime;

    @Schema(description = "规则生效结束时间（NULL=永久生效）")
    private LocalDateTime effectiveEndTime;

    @Schema(description = "规则启用状态：1-启用 0-停用")
    private Integer isActive;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

}
