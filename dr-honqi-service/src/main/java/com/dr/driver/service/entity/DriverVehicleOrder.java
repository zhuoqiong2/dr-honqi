package com.dr.driver.service.entity;

import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 租车订单表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "租车订单表")
public class DriverVehicleOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "订单ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "司机ID（FK→driver）")
    private Long driverId;

    @Schema(description = "租赁车辆ID（FK→vehicle）")
    private Long vehicleId;

    @Schema(description = "订单编号")
    private String orderNo;

    @Schema(description = "预计取车时间")
    private LocalDateTime expectPickupTime;

    @Schema(description = "实际取车时间")
    private LocalDateTime actualPickupTime;

    @Schema(description = "预计还车时间")
    private LocalDateTime expectReturnTime;

    @Schema(description = "实际还车时间")
    private LocalDateTime actualReturnTime;

    @Schema(description = "实际租车时长（小时）")
    private BigDecimal rentalDuration;

    @Schema(description = "行驶里程（公里）")
    private BigDecimal drivingMileage;

    @Schema(description = "pos总金额")
    private BigDecimal posMoneyTotal;

    @Schema(description = "pos笔数")
    private Integer posCount;

    @Schema(description = "pos现金金额")
    private BigDecimal posCashAmount;

    @Schema(description = "pos现金笔数")
    private Integer posCashCount;

    @Schema(description = "pos是否结算：0-未结算，1-已结算")
    private Integer posSettleStatus;

    @Schema(description = "公里数+警报日常结算：0-未结算，1-已结算")
    private Integer dailySettleStatus;

    @Schema(description = "上次切割时间点")
    private LocalDateTime lastSplitTime;

    @Schema(description = "营运里程")
    private BigDecimal mileMeterTotal;

    @Schema(description = "空车里程")
    private BigDecimal emptyMilemeterTotal;

    @Schema(description = "状态：0-运行中，1-以结单")
    private Integer orderStatus;

    @Schema(description = "是否有安全驾驶违规：0-无，1-有")
    private Integer hasViolation;

    @Schema(description = "安全驾驶违规次数")
    private Integer violationCount;

    @Schema(description = "总租金（元）")
    private BigDecimal totalRent;

    @Schema(description = "支付状态：0=未支付，1=已支付")
    private Integer paymentStatus;

    @Schema(description = "备注")
    private String remarks;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;

    @Schema(description = "司机用户名（非数据库字段）")
    @TableField(exist = false)
    private String driverUsername;

    @Schema(description = "车牌号（非数据库字段）")
    @TableField(exist = false)
    private String licensePlate;


}
