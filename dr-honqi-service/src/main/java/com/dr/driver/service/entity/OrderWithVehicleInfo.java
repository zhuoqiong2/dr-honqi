package com.dr.driver.service.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单和车辆信息关联实体
 */
@Data
public class OrderWithVehicleInfo {

    /**
     * 订单ID
     */
    private Long orderId;

    /**
     * 订单编号
     */
    private String orderNo;

    /**
     * 司机ID
     */
    private Long driverId;

    /**
     * 车辆ID
     */
    private Long vehicleId;

    /**
     * 订单状态
     */
    private Integer orderStatus;

    /**
     * 预计取车时间
     */
    private String expectPickupTime;

    /**
     * 预计还车时间
     */
    private String expectReturnTime;

    /**
     * 实际取车时间
     */
    private String actualPickupTime;

    /**
     * 实际还车时间
     */
    private String actualReturnTime;

    /**
     * 上次切割时间
     */
    private String lastSplitTime;

    /**
     * 车牌号
     */
    private String licensePlate;

    /**
     * 指定单位(如:HKSD)
     */
    private String tenantNo;

}
