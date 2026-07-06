package com.dr.driver.common.common.enums;

import lombok.Getter;

@Getter
public enum LoginStatusEnum {
    DISABLED(0, "禁用"),
    NORMAL(1, "正常"),
    FROZEN(2, "冻结");

    private final int code;
    private final String desc;

    LoginStatusEnum(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
