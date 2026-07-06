package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 司机等级晋升配置表
 */
@Data
@TableName("driver_level_promotion")
@Schema(description = "司机等级晋升配置表")
public class DriverLevelPromotion implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    @Schema(description = "等级（1-5）")
    private Integer level;

    @Schema(description = "等级名称")
    private String levelName;

    @Schema(description = "累计里程要求(km)")
    private Integer requiredMileage;

    @Schema(description = "累计POS交易要求(HKD)")
    private BigDecimal requiredPosAmount;

    @Schema(description = "最低质素评分要求")
    private Integer requiredQualityScore;

    @Schema(description = "月活跃班数要求")
    private Integer requiredMonthlyShifts;

    @Schema(description = "维持月活跃班数")
    private Integer maintainMonthlyShifts;

    @Schema(description = "维持质素评分")
    private Integer maintainQualityScore;

    @Schema(description = "维持月度POS交易")
    private BigDecimal maintainPosAmount;

    @Schema(description = "预计升级月数")
    private Integer estimatedMonths;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}