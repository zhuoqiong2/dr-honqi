package com.dr.driver.common.common.dto.response.app;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户免租购买记录响应
 */
@Data
public class FreeDayPurchaseResponse {

    /**
     * 商品等级
     */
    private Integer dayId;

    /**
     * 消耗RWB数量
     */
    private Long rwbAmount;

    /**
     * 状态：0=未使用，1=已使用
     */
    private Integer status;

    /**
     * 车牌号
     */
    private String licensePlate;

    /**
     * 购买时间
     */
    private LocalDateTime createTime;
}