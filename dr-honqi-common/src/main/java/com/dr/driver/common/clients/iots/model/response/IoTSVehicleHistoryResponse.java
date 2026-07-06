package com.dr.driver.common.clients.iots.model.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * IoT设备服务-车辆历史轨迹响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class IoTSVehicleHistoryResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Boolean Success;
    private String ResultMsg;
    private Object Data;
}
