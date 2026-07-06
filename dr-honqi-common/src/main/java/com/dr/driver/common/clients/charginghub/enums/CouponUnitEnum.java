package com.dr.driver.common.clients.charginghub.enums;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 优惠券折扣类型枚举
 */
@Getter
@AllArgsConstructor
public enum CouponUnitEnum {
    PERCENTAGE("PERCENTAGE", "百分比"),
    KW("KW", "千瓦时"),
    PRICE("PRICE", "港币HKD");

    @JsonValue
    private final String code;
    private final String desc;

    public static CouponUnitEnum getByCode(String code) {
        for (CouponUnitEnum unit : values()) {
            if (unit.getCode().equals(code)) {
                return unit;
            }
        }
        return null;
    }
}
