package com.dr.driver.common.common.enums;

import com.dr.driver.common.common.constant.BusinessConstant;
import lombok.Getter;
@Getter
public enum SmsTypeEnum {
    REGISTER(BusinessConstant.SMS_TYPE_REGISTER, "注册"),
    LOGIN(BusinessConstant.SMS_TYPE_LOGIN, "登录"),
    RESET_PWD(BusinessConstant.SMS_TYPE_RESET_PWD, "重置密码");

    private final String code;
    private final String desc;

    SmsTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static boolean isValid(String type) {
        for (SmsTypeEnum e : values()) {
            if (e.code.equals(type)) {
                return true;
            }
        }
        return false;
    }
}
