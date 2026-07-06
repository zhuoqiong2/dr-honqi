package com.dr.driver.common.clients.iots.model.request;

import lombok.Data;

import java.io.Serializable;

/**
 * IoT设备服务-ADAS报警查询请求
 */
@Data
public class IoTSAdasAlarmRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String accessToken;
    private String vehPlate;
    private String beginTime;
    private String endTime;
}