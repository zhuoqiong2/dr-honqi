package com.dr.driver.common.clients.dragonrisehk.enums;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * App服务响应状态枚举
 */
@Getter
@AllArgsConstructor
public enum AppResponseStatusEnum {

    SUCCESS("success", "成功"),
    FAIL("fail", "失败");

    @JsonValue
    private final String code;
    private final String desc;

    public static AppResponseStatusEnum getByCode(String code) {
        for (AppResponseStatusEnum status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }
}
