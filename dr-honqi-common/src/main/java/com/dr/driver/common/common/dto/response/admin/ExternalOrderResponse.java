package com.dr.driver.common.common.dto.response.admin;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 外部API订单查询响应
 */
@Data
public class ExternalOrderResponse {

    /**
     * 司机手机号
     */
    private String driverPhone;

    /**
     * 车牌号
     */
    private String licensePlate;

    /**
     * 取车时间
     */
    private LocalDateTime startTime;

    /**
     * 还车时间
     */
    private LocalDateTime endTime;
}