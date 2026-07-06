package com.dr.driver.common.common.dto.response.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "成就配置响应")
public class AchievementConfigResponse {

    @Schema(description = "成就代码")
    private String achievementCode;

    @Schema(description = "成就名称")
    private String achievementName;

    @Schema(description = "分类（1-换电站 2-换电忠诚 3-里程 4-数码先锋）")
    private Integer category;

    @Schema(description = "分类名称")
    private String categoryName;

    @Schema(description = "目标值")
    private Integer targetValue;

    @Schema(description = "RWB奖励数量")
    private Integer rwbReward;

    @Schema(description = "当前进度值（用户已完成的进度）")
    private Integer currentValue;

    @Schema(description = "状态(0-进行中 1-已完成 2-已领取奖励)")
    private Integer status;

    @Schema(description = "完成进度百分比")
    private Integer progressPercent;
}
