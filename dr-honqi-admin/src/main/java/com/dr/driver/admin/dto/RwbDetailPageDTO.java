package com.dr.driver.admin.dto;

import com.dr.driver.common.common.dto.PageLimit;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 司机月度RWB明细记录分页DTO
 */
@Data
public class RwbDetailPageDTO extends PageLimit {

    @Schema(description = "关联RWB结算主表ID")
    private Long rwbMainId;

}
