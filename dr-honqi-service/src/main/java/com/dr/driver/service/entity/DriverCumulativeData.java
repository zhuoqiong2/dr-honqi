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
 * 司机累计数据表
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("driver_cumulative_data")
@Schema(description = "司机累计数据表")
public class DriverCumulativeData implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "累计里程(km)")
    private BigDecimal totalMileage;

    @Schema(description = "累计POS交易(HKD)")
    private BigDecimal totalPosAmount;

    @Schema(description = "累计换电次数")
    private Integer totalPowerSwapCount;

    @Schema(description = "累计充电次数")
    private Integer totalChargingCount;

    @Schema(description = "连续工作天数")
    private Integer consecutiveWorkDays;

    @Schema(description = "连续安全驾驶里程")
    private Integer continuousSafeMileage;

    @Schema(description = "当前等级")
    private Integer currentLevel;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
