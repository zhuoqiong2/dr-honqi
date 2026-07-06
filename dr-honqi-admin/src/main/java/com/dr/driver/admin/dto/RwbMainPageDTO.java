package com.dr.driver.admin.dto;

import com.dr.driver.common.common.dto.PageLimit;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 司机月度RWB结算主表分页DTO
 */
@Data
public class RwbMainPageDTO extends PageLimit {

    @Schema(description = "RWB计算规则配置ID")
    private Integer rwbRuleId;

}
