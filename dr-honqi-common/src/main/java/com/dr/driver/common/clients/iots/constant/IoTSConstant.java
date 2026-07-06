package com.dr.driver.common.clients.iots.constant;

/**
 * IoT设备服务(IoTS) API常量
 */
public class IoTSConstant {

    /**
     * API基础URL
     */
    public static final String BASE_URL = "https://iots.dragonrise.io:10008";

    /**
     * API端点
     */
    public static final String ENDPOINT_TOKEN = "/MediaAPI/Token";
    public static final String ENDPOINT_BUSINESS_DETAIL = "/MediaAPI/Business/ReadDetailRecords";
    public static final String ENDPOINT_VEHICLE_HISTORY = "/MediaAPI/DynData/ReadHistoryData";
    public static final String ENDPOINT_VEHICLE_INFO = "/MediaAPI/Vehicle/ReadVehicleInfo";
    public static final String ENDPOINT_ADAS_ALARM = "/MediaAPI/Alarm/ReadADASAlarmData";

    /**
     * Token参数
     */
    public static final String TOKEN_PARAM = "Token=HKSD";
}
