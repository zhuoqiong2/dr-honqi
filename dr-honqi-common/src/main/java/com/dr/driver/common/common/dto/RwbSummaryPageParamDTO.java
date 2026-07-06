package com.dr.driver.common.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * RWB综合分页查询请求DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "RWB综合分页查询请求DTO")
public class RwbSummaryPageParamDTO extends PageLimit {

    @Schema(description = "开始日期（格式：yyyy-MM-dd）")
    private String startDate;

    @Schema(description = "结束日期（格式：yyyy-MM-dd）")
    private String endDate;

    @Schema(description = "司机姓名（模糊查询）")
    private String driverName;

    @Schema(description = "排除的用户名列表")
    private List<String> excludeUsernames;
}