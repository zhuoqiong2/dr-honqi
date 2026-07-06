package com.dr.driver.common.common.enums;


import lombok.Getter;

@Getter
public enum AccountStatusEnum {
    UN_ACTIVATED(0, "未激活"),
    NORMAL(1, "正常"),
    FORBIDDEN(2, "封禁"),
    CANCELLED(3, "已注销");

    private final int code;
    private final String desc;

    AccountStatusEnum(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
