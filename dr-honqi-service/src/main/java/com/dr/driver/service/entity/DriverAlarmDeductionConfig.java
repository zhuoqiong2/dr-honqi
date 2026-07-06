package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 报警扣分配置表
 */
@Data
@Schema(description = "报警扣分配置表")
@TableName("driver_alarm_deduction_config")
public class DriverAlarmDeductionConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    @Schema(description = "报警类型编码，如：101001")
    private String alarmType;

    @Schema(description = "报警类型名称，如：疲劳驾驶")
    private String alarmName;

    @Schema(description = "扣分分值")
    private Integer deductionScore;

    @Schema(description = "单月最大扣分次数，0或不填表示不限制")
    private Integer maxDeductionCount;

    @Schema(description = "是否启用，1-是，0-否")
    private Integer isActive;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}