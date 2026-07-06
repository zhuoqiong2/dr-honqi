package com.dr.driver.common.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 素质评分综合分页查询请求DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "素质评分综合分页查询请求DTO")
public class QualityScoreSummaryPageParamDTO extends PageLimit {

    @Schema(description = "日期（格式：yyyy-MM-dd）")
    private String date;

    @Schema(description = "司机姓名（模糊查询）")
    private String driverName;
}