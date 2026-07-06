package com.dr.driver.service.entity;

import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 质素评分维度配置表
 * </p>
 *
 * @author system
 * @since 2026-02-05
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "质素评分维度配置表")
public class DriverQualityScoreConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "维度主键ID，自增")
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    @Schema(description = "评分维度名称，如：安全驾驶")
    private String dimensionName;

    @Schema(description = "基础分数")
    private BigDecimal baseScore;

    @Schema(description = "权重")
    private BigDecimal dimensionWeight;

    @Schema(description = "是否允许扣分，1-是（最低可扣至0），0-否（只有满分/0分两档）")
    private Integer isDeductible;

    @Schema(description = "规则生效开始时间（支持未来时间，如：2026-02-07 00:00:00）")
    private LocalDateTime effectiveStartTime;

    @Schema(description = "规则生效结束时间（NULL表示永久生效，不设置失效时间）")
    private LocalDateTime effectiveEndTime;

    @Schema(description = "该维度是否启用，1-是，0-否")
    private Integer isActive;

    @Schema(description = "配置创建时间")
    private LocalDateTime createTime;

    @Schema(description = "配置更新时间")
    private LocalDateTime updateTime;

}
