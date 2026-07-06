package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 司机月度统计数据表
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("driver_monthly_stats")
@Schema(description = "司机月度统计数据表")
public class DriverMonthlyStats implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "统计月份(YYYYMM)")
    private String statisticsMonth;

    @Schema(description = "本月换电次数")
    private Integer monthlyPowerSwapCount;

    @Schema(description = "本月出勤天数")
    private Integer monthlyWorkDays;

    @Schema(description = "本月行驶里程")
    private BigDecimal monthlyMileage;

    @Schema(description = "本月POS交易")
    private BigDecimal monthlyPosAmount;

    @Schema(description = "换电加分(上个月换算)")
    private Integer swapBonus;

    @Schema(description = "出勤加分(上个月换算)")
    private Integer attendanceBonus;

    @Schema(description = "是否已换算(0=未换算,1=已换算)")
    private Integer isConverted;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}