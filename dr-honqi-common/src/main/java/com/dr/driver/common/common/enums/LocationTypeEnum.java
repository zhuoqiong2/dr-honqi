package com.dr.driver.common.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum LocationTypeEnum {

    CHARGING_STATION(0, "充电桩"),
    REPAIR_STATION(1, "维修站"),
    RECYCLING_STATION(2, "回收站");

    private final Integer code;
    private final String desc;

    public static LocationTypeEnum fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (LocationTypeEnum type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }
}