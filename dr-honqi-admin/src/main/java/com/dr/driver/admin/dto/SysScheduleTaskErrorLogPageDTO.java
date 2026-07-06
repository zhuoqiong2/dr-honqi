package com.dr.driver.admin.dto;

import com.dr.driver.common.common.dto.PageLimit;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 定时任务异常日志分页DTO
 */
@Data
@Schema(description = "定时任务异常日志分页DTO")
public class SysScheduleTaskErrorLogPageDTO extends PageLimit {

    @Schema(description = "任务编码")
    private String taskCode;

    @Schema(description = "处理状态：0-未处理，1-已处理")
    private Integer handleStatus;

    @Schema(description = "开始时间")
    private String startTime;

    @Schema(description = "结束时间")
    private String endTime;

}
