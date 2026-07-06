package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 报警扣分配置更新DTO
 */
@Data
@Schema(description = "报警扣分配置更新DTO")
public class AlarmDeductionUpdateDTO {

    @NotNull(message = "ID不能为空")
    @Schema(description = "配置ID")
    private Integer id;

    @Schema(description = "扣分分值")
    private Integer deductionScore;

    @Schema(description = "单月最大扣分次数，0或不填表示不限制")
    private Integer maxDeductionCount;
}