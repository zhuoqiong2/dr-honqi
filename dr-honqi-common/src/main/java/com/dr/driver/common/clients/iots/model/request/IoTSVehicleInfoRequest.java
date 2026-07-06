package com.dr.driver.common.clients.iots.model.request;

import lombok.Data;

import java.io.Serializable;

/**
 * IoT设备服务-车辆信息查询请求
 */
@Data
public class IoTSVehicleInfoRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String accessToken;
    private String vehPlate;
}
