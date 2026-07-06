package com.dr.driver.admin.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 手动执行定时任务请求
 */
@Data
@Schema(description = "手动执行定时任务请求")
public class TaskExecuteRequest {

    @Schema(description = "任务ID")
    private Long id;

    @Schema(description = "任务参数字符串（JSON格式：{\"startTime\":\"yyyy-MM-dd\",\"endTime\":\"yyyy-MM-dd\",\"driverIds\":\"1,2,3,4\"}）")
    private String taskParams;
}