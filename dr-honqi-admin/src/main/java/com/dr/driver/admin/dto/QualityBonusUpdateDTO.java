package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 质素加分配置更新DTO
 */
@Data
@Schema(description = "质素加分配置更新DTO")
public class QualityBonusUpdateDTO {

    @NotNull(message = "ID不能为空")
    @Schema(description = "配置ID")
    private Integer id;

    @Schema(description = "加分分值")
    private BigDecimal bonusScore;

    @Schema(description = "最大加分次数")
    private Integer maxBonusCount;

    @Schema(description = "最大加分总分")
    private BigDecimal maxBonusScore;
}