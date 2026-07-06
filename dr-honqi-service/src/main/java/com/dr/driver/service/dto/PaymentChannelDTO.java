package com.dr.driver.service.dto;

import lombok.Data;

/**
 * 支付渠道DTO
 */
@Data
public class PaymentChannelDTO {

    /**
     * 渠道编码
     */
    private String channelCode;

    /**
     * 渠道名称
     */
    private String channelName;

    /**
     * 状态：1-可用，0-不可用
     */
    private Integer status;

    /**
     * 图标URL
     */
    private String iconUrl;

}
