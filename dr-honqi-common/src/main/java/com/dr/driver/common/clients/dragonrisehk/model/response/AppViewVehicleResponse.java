package com.dr.driver.common.clients.dragonrisehk.model.response;

import lombok.Data;

import java.io.Serializable;

/**
 * TridentAPI/realtime 车辆实时数据响应
 */
@Data
public class AppViewVehicleResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Boolean success;
    private String message;
    private String errorMsg;
    private Integer code;
    private ResultData[] ResultData;

    /**
     * 实时车辆数据
     */
    @Data
    public static class ResultData implements Serializable {
        private static final long serialVersionUID = 1L;

        private Integer AccState;
        private Integer Alarm;
        private Double Angle;
        private String CompanyId;
        private String CompanyName;
        private String DeviceId;
        private Double Latitude;
        private String LicenseColor;
        private Integer Locate;
        private Double Longitude;
        private String VehNum;
        private Double Velocity;
        private String district;
    }
}