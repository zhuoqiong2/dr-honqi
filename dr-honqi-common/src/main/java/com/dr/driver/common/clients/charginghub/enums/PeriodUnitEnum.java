package com.dr.driver.common.clients.charginghub.enums;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 有效期单位枚举
 */
@Getter
@AllArgsConstructor
public enum PeriodUnitEnum {
    HOUR("HOUR", "小时"),
    DAY("DAY", "天"),
    WEEK("WEEK", "周"),
    MONTH("MONTH", "月"),
    YEAR("YEAR", "年");

    @JsonValue
    private final String code;
    private final String desc;

    public static PeriodUnitEnum getByCode(String code) {
        for (PeriodUnitEnum unit : values()) {
            if (unit.getCode().equals(code)) {
                return unit;
            }
        }
        return null;
    }
}
