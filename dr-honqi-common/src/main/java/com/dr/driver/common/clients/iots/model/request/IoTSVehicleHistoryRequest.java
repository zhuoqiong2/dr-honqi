package com.dr.driver.common.clients.iots.model.request;

import lombok.Data;

import java.io.Serializable;

/**
 * IoT设备服务-车辆历史轨迹查询请求
 */
@Data
public class IoTSVehicleHistoryRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String accessToken;
    private String beginTime;
    private String endTime;
    private String vehNum;
    private Integer coordType;
}
