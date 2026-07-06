package com.dr.driver.common.common.dto.response.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "月份占比详情")
public class MonthlyRatioDetail {

    @Schema(description = "月份，格式YYYYMM")
    private String month;

    @Schema(description = "POS次数")
    private Integer posCount;

    @Schema(description = "现金次数")
    private Integer cashCount;

    @Schema(description = "POS占比")
    private Integer ratio;

    @Schema(description = "是否达标")
    private Boolean qualified;
}