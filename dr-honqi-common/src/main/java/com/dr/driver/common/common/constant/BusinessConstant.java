package com.dr.driver.common.common.constant;

public class BusinessConstant {
    // 验证码类型
    public static final String SMS_TYPE_REGISTER = "register";
    public static final String SMS_TYPE_LOGIN = "login";
    public static final String SMS_TYPE_RESET_PWD = "resetPwd";

    // 验证码有效期（分钟）
    public static final int SMS_CODE_EXPIRE_MINUTES = 5;

    // 短信发送限制
    public static final int SMS_IP_LIMIT_PER_MINUTE = 1;       // 每IP每分钟最多发送1条
    public static final int SMS_PHONE_LIMIT_PER_DAY = 10;      // 每手机号每天最多发送10条
    public static final int SMS_MAX_ERROR_COUNT = 5;            // 验证码错误5次后锁定
    public static final int SMS_ERROR_LOCK_MINUTES = 30;        // 错误锁定30分钟

    // 密码最小长度
    public static final int PASSWORD_MIN_LENGTH = 6;
}
