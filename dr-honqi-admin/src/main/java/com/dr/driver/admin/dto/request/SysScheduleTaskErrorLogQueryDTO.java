package com.dr.driver.admin.dto.request;

import com.dr.driver.common.common.dto.PageLimit;
import com.dr.driver.common.common.util.RateLimiterUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 定时任务异常日志查询DTO
 *
 * @author lizhuoqiong
 * @since 2026-01-28
 */
@Data
@Schema(description = "定时任务异常日志查询DTO")
public class SysScheduleTaskErrorLogQueryDTO extends PageLimit {

    @Schema(description = "任务编码")
    private String taskCode;

    @Schema(description = "处理状态")
    private Integer handleStatus;

    @Schema(description = "开始时间")
    private String startTime;

    @Schema(description = "结束时间")
    private String endTime;

}
