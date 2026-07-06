package com.dr.driver.common.clients.iots.enums;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 坐标类型枚举
 */
@Getter
@AllArgsConstructor
public enum IoTSCoordTypeEnum {

    WGS84("WGS84", "WGS84坐标系"),
    GCJ02("GCJ02", "国测局坐标系"),
    BD09("BD09", "百度坐标系");

    @JsonValue
    private final String code;
    private final String desc;

    public static IoTSCoordTypeEnum getByCode(String code) {
        for (IoTSCoordTypeEnum type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        return null;
    }
}
