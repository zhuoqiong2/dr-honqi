package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * ChargingHub配额表
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("charging_hub_quota")
@Schema(description = "ChargingHub配额表")
public class ChargingHubQuota implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "配额类型：PERCENTAGE/KW/PRICE")
    private String unit;

    @Schema(description = "配额值")
    private Integer quotaValue;

    @Schema(description = "总配额")
    private Integer totalQuota;

    @Schema(description = "剩余配额")
    private Integer remainingQuota;

    @Schema(description = "配额日期")
    private LocalDate quotaDate;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}