package com.dr.driver.common.clients.charginghub.enums;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 优惠券状态枚举
 */
@Getter
@AllArgsConstructor
public enum CouponStatusEnum {
    ACTIVE("ACTIVE", "活跃"),
    EXPIRED("EXPIRED", "过期"),
    USED("USED", "已使用"),
    REVOKED("REVOKED", "已撤销"),
    VOID("VOID", "作废");

    @JsonValue
    private final String code;
    private final String desc;

    public static CouponStatusEnum getByCode(String code) {
        for (CouponStatusEnum status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }
}
