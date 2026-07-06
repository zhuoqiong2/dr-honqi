package com.dr.driver.admin.dto;

import com.dr.driver.common.common.dto.PageLimit;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * RWA人脸比较记录分页DTO
 */
@Data
public class DriverRwaFaceComparisonRecordPageDTO extends PageLimit {

    @Schema(description = "车牌号")
    private String vid;

    @Schema(description = "匹配状态：0-未匹配，1-匹配成功，2-匹配失败")
    private Integer matchStatus;

}
