package com.dr.honqi.admin.dto;

import com.dr.honqi.common.common.dto.PageLimit;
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
