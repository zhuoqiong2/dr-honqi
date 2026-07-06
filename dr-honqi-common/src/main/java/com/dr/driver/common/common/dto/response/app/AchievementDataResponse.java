package com.dr.driver.common.common.dto.response.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Schema(description = "成就数据响应")
public class AchievementDataResponse {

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

    @Schema(description = "计算类型: single-单月, consecutive-连续N月, annual-全年, daily-按天累计, unlimited-无限制")
    private String calcType;

    @Schema(description = "连续月数要求")
    private Integer requiredMonths;

    @Schema(description = "状态(0-进行中 1-已完成 2-已领取奖励)")
    private Integer status;

    @Schema(description = "当前进度值")
    private Integer currentValue;

    @Schema(description = "达标月份详情列表(仅category=4使用)")
    private List<MonthlyRatioDetail> monthlyDetails;
}
