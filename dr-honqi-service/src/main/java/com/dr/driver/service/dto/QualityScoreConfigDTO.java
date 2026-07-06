package com.dr.driver.service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 质素评分配置 DTO
 */
@Data
@Schema(description = "质素评分配置")
public class QualityScoreConfigDTO {

    @Schema(description = "维度ID")
    private Integer id;

    @Schema(description = "评分维度名称，如：安全驾驶")
    private String dimensionName;

    @Schema(description = "基础分数")
    private java.math.BigDecimal baseScore;

    @Schema(description = "权重")
    private java.math.BigDecimal dimensionWeight;

    @Schema(description = "是否允许扣分，1-是（最低可扣至0），0-否（只有满分/0分两档）")
    private Integer isDeductible;

    @Schema(description = "规则生效开始时间")
    private java.time.LocalDateTime effectiveStartTime;

    @Schema(description = "规则生效结束时间（NULL表示永久生效）")
    private java.time.LocalDateTime effectiveEndTime;

    @Schema(description = "该维度是否启用，1-是，0-否")
    private Integer isActive;

}
