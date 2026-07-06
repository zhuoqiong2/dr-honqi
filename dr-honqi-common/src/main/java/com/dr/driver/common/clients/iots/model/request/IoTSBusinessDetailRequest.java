package com.dr.driver.common.clients.iots.model.request;

import lombok.Data;

import java.io.Serializable;

/**
 * IoT设备服务-营运明细查询请求
 */
@Data
public class IoTSBusinessDetailRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 访问令牌
     */
    private String accessToken;

    /**
     * 车牌号
     */
    private String vehPlate;

    /**
     * 开始时间
     */
    private String beginTime;

    /**
     * 结束时间
     */
    private String endTime;
}
