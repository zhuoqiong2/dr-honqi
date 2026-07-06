package com.dr.driver.common.common.enums;

import lombok.Getter;

/**
 * 异常类型枚举
 */
@Getter
public enum ExceptionTypeEnum {
    BUSINESS_EXCEPTION(1000, "业务异常"),
    THIRD_PARTY_EXCEPTION(2000, "第三方接口异常"),
    SYSTEM_EXCEPTION(3000, "系统异常"),
    PARAM_EXCEPTION(4000, "参数校验异常");

    private final int code;
    private final String desc;

    ExceptionTypeEnum(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
