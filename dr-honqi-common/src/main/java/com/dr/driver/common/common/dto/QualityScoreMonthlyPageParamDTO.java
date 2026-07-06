package com.dr.driver.common.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 月度素质评分分页查询请求DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "月度素质评分分页查询请求DTO")
public class QualityScoreMonthlyPageParamDTO extends PageLimit {

    @Schema(description = "评分月份（格式：yyyy-MM）")
    private String scoreMonth;

    @Schema(description = "司机姓名（模糊查询）")
    private String driverName;
}