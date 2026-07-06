package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.io.Serializable;

/**
 * 订单事件详情表（用于跨天订单的里程分割记录）
 *
 * @author lizhuoqiong
 * @since 2026-05-15
 */
@Data
@Accessors(chain = true)
@TableName("driver_vehicle_order_event_detail")
@Schema(description = "订单事件详情表")
public class DriverVehicleOrderEventDetail implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "原始订单ID")
    private Long originalOrderId;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "车辆ID")
    private Long vehicleId;

    @Schema(description = "分割日期")
    private LocalDate splitDate;

    @Schema(description = "开始时间")
    private LocalDateTime startTime;

    @Schema(description = "结束时间")
    private LocalDateTime endTime;

    @Schema(description = "分割里程(公里)")
    private BigDecimal splitMileage;

    @Schema(description = "POS电子支付金额(HKD)")
    private BigDecimal posAmount;

    @Schema(description = "POS电子支付笔数")
    private Integer posCount;

    @Schema(description = "现金金额(HKD)")
    private BigDecimal cashAmount;

    @Schema(description = "现金笔数")
    private Integer cashCount;

    @Schema(description = "RWB产出")
    private BigDecimal rwbAmount;

    @Schema(description = "是否截断 0-否 1-是(未打下班卡)")
    private Integer isTruncate;

    @Schema(description = "POS是否结算：0-未结算 1-已结算")
    private Integer posSettleStatus;

    @Schema(description = "公里数+警报日常结算：0-未结算 1-已结算")
    private Integer dailySettleStatus;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;

    /**
     * 司机手机号（非数据库字段，从driver_user表关联获取）
     */
    @TableField(exist = false)
    private String driverPhone;
}