package com.dr.driver.common.common.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 后台管理-订单列表响应
 */
@Data
@Schema(description = "后台管理-订单列表响应")
public class AdminOrderResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "订单ID")
    private Long id;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "车辆ID")
    private Long vehicleId;

    @Schema(description = "订单编号")
    private String orderNo;

    @Schema(description = "实际取车时间")
    private LocalDateTime actualPickupTime;

    @Schema(description = "实际还车时间")
    private LocalDateTime actualReturnTime;

    @Schema(description = "实际租车时长（小时）")
    private BigDecimal rentalDuration;

    @Schema(description = "行驶里程（公里）")
    private BigDecimal drivingMileage;

    @Schema(description = "状态：0-运行中，1-已结单")
    private Integer orderStatus;

    @Schema(description = "总租金（元）")
    private BigDecimal totalRent;

    @Schema(description = "支付状态：0=未支付，1=已支付")
    private Integer paymentStatus;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;

    @Schema(description = "备注")
    private String remarks;

    @Schema(description = "POS总金额")
    private BigDecimal posMoneyTotal;

    @Schema(description = "POS笔数")
    private Integer posCount;

    @Schema(description = "POS现金金额")
    private BigDecimal posCashAmount;

    @Schema(description = "POS现金笔数")
    private Integer posCashCount;

    @Schema(description = "是否有安全驾驶违规：0-无，1-有")
    private Integer hasViolation;

    @Schema(description = "安全驾驶违规次数")
    private Integer violationCount;

    @Schema(description = "POS结算状态：0-未结算，1-已结算")
    private Integer posSettleStatus;

    @Schema(description = "日常结算状态：0-未结算，1-已结算")
    private Integer dailySettleStatus;

    @Schema(description = "司机用户名")
    private String driverUsername;

    @Schema(description = "车牌号")
    private String licensePlate;
}