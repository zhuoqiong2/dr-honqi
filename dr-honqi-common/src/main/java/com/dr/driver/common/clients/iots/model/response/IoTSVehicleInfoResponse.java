package com.dr.driver.common.clients.iots.model.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * IoT设备服务-车辆信息响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class IoTSVehicleInfoResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer ResultState;
    private String ResultMessage;
    private Integer TotalRows;
    private List<VehicleData> ResultData;

    /**
     * 车辆数据内部类
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VehicleData implements Serializable {
        private static final long serialVersionUID = 1L;

        private Integer VehId;
        private Integer TenantId;
        private String TenantNo;
        private String DeviceId;
        private String VehNum;           // 车牌号
        private String LicenseColor;
        private Integer CompanyId;
        private String CompanyName;
        private Boolean Alarm;
        private Integer Height;
        private Double Velocity;          // 速度
        private Double Longitude;         // 经度
        private Double Latitude;          // 纬度
        private Double Angle;             // 角度
        private String CurrentDateTime;   // 当前时间
        private Boolean Locate;
        private Integer TaxiStatus;
        private Boolean AccState;
        private Boolean ReserveStatus;
        private Boolean ServiceStatus;
        private Boolean TaximeterStatus;
        private String Temperature;
        private String TransType;
        private Integer SatellitesNum;
        private Integer AlarmValue;
        private Integer Alarm_14_0Value;
        private Integer Alarm_E4_0Value;
    }
}