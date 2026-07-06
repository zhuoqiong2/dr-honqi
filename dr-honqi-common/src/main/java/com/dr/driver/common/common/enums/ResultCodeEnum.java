package com.dr.driver.common.common.enums;

import com.dr.driver.common.common.constant.HttpStatusConstant;
import lombok.Getter;

@Getter
public enum ResultCodeEnum {
    SUCCESS(200, "操作成功"),
    PARAM_ERROR(400, "参数错误"),
    SMS_CODE_ERROR(400, "验证码错误或已过期"),
    SMS_SEND_FREQUENT(400, "验证码发送过于频繁"),
    USERNAME_EXIST(400, "用户名已存在"),
    PHONE_EXIST(400, "手机号已注册"),
    USER_NOT_FOUND(400, "用户不存在"),
    PASSWORD_ERROR(400, "密码错误"),
    ACCOUNT_FORBIDDEN(403, "账号已封禁"),
    ACCOUNT_CANCELLED(403, "账号已注销"),
    TOKEN_MISSING(401, "Token is missing!"),
    TOKEN_INVALID_OR_EXPIRED(401, "Token invalid/expired!"),
    TOKEN_INVALID(401, "token无效或已过期"),
    PERMISSION_DENIED(403, "权限不足"),
    SYSTEM_ERROR(500, "系统异常"),
    SYSTEM_BUSY(400, "请求频繁请稍后再试"),

    PHONE_FORMAT_INCORRECT(1001, "手机号格式有误"),
    FAILED_PLACE_RENTAL_ORDER(1002, "租车下单失败"),
    FACE_VERIFICATION_FAILED(1003, "人脸认证失败"),
    FACE_RECOGNITION_FAILED(1004, "人脸识别失败"),
    FAILED_WITHDRAW(1005, "提现失败"),
    FAILED_RECHARGE(1006, "充值失败"),
    DATA_NOT_FOUND(404, "数据不存在"),
    LEVEL_PROMOTION_FAILED(400, "不满足晋升条件"),
    TOKEN_REPLACED(401, "账号已在其他设备登录"),
    TOKEN_LOGGED_OUT(401, "账号已退出"),
    ;

    private final int code;
    private final String msg;

    ResultCodeEnum(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }
}
