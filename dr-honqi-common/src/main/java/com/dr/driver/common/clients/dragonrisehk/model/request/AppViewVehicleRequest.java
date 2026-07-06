package com.dr.driver.common.clients.dragonrisehk.model.request;

import lombok.Data;

import java.io.Serializable;

/**
 * App服务-车辆查询请求
 */
@Data
public class AppViewVehicleRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String plate;
}
