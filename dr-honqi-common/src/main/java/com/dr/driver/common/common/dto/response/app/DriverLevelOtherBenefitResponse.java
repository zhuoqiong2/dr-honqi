package com.dr.driver.common.common.dto.response.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "等级其他权益响应")
public class DriverLevelOtherBenefitResponse {

    @Schema(description = "等级（1-5）")
    private Integer level;

    @Schema(description = "等级名称")
    private String levelName;

    @Schema(description = "等级英文名")
    private String levelNameEn;

    @Schema(description = "专属客服(0-否 1-是)")
    private Integer hasExclusiveService;

    @Schema(description = "实体徽章(0-否 1-是)")
    private Integer hasBadge;

    @Schema(description = "年度活动(0-否 1-是)")
    private Integer hasAnnualEvent;

    @Schema(description = "RWA转换资格(0-否 1-是)")
    private Integer hasRwaQualification;

    @Schema(description = "VIP席位(0-否 1-是)")
    private Integer hasVipSeat;
}
