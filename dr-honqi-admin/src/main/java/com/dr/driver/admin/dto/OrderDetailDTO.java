package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单详情DTO（包含订单和事件详情）
 */
@Data
@Schema(description = "订单详情DTO")
public class OrderDetailDTO {

    @Schema(description = "订单ID")
    private Long id;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "车辆ID")
    private Long vehicleId;

    @Schema(description = "订单状态：0-待取车 1-使用中 2-已完成 3-已取消")
    private Integer orderStatus;

    @Schema(description = "实际取车时间")
    private LocalDateTime actualPickupTime;

    @Schema(description = "实际还车时间")
    private LocalDateTime actualReturnTime;

    @Schema(description = "行驶里程(公里)")
    private BigDecimal drivingMileage;

    @Schema(description = "POS电子支付总金额(HKD)")
    private BigDecimal posMoneyTotal;

    @Schema(description = "POS电子支付笔数")
    private Integer posCount;

    @Schema(description = "POS现金总金额(HKD)")
    private BigDecimal posCashAmount;

    @Schema(description = "POS现金笔数")
    private Integer posCashCount;

    @Schema(description = "车牌号")
    private String licensePlate;

    @Schema(description = "订单编号")
    private String orderNo;

    @Schema(description = "司机用户名")
    private String driverUsername;

    @Schema(description = "司机电话")
    private String driverPhone;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;

    @Schema(description = "订单事件详情列表")
    private List<EventDetailItem> eventDetails;

    @Data
    @Schema(description = "订单事件详情")
    public static class EventDetailItem {

        @Schema(description = "主键ID")
        private Long id;

        @Schema(description = "原始订单ID")
        private Long originalOrderId;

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

        @Schema(description = "是否截断 0-否 1-是")
        private Integer isTruncate;

        @Schema(description = "POS结算状态：0-未结算 1-已结算")
        private Integer posSettleStatus;

        @Schema(description = "日常结算状态：0-未结算 1-已结算")
        private Integer dailySettleStatus;
    }
}