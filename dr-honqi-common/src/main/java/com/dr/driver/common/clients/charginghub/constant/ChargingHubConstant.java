package com.dr.driver.common.clients.charginghub.constant;

/**
 * 充电中心(Charging Hub) API常量
 */
public class ChargingHubConstant {

    /**
     * API基础URL
     */
    // 测试环境
    public static final String BASE_URL_DEV = "https://api-dev.charginghub.app/dev/partner/api";
    // 生产环境
    public static final String BASE_URL_PROD = "https://api.charginghub.app/prod/partner/api";

    /**
     * API端点
     */
    public static final String ENDPOINT_COUPON_GENERATE = "/coupon/generate";
    public static final String ENDPOINT_COUPON_LIST = "/coupon/list";
    public static final String ENDPOINT_COUPON_DETAIL = "/coupon/detail";
    public static final String ENDPOINT_COUPON_REVOKE = "/coupon/revoke";
    public static final String ENDPOINT_PLAN_QUOTA = "/plan/quota";
    public static final String ENDPOINT_PLAN_LIST = "/plan/list";

    /**
     * 请求头常量
     */
    public static final String HEADER_CHECKSUM = "CH-Checksum";
    public static final String HEADER_TIMESTAMP = "CH-Timestamp";
    public static final String HEADER_CLIENT_ID = "CH-ClientId";
    public static final String HEADER_CLIENT_KEY = "CH-ClientKey";

    /**
     * 错误代码
     */
    public static final String ERROR_INVALID_CHECKSUM = "01";
    public static final String ERROR_INVALID_REQUEST_BODY = "02";
    public static final String ERROR_LIMIT_EXCEEDED = "11";
    public static final String ERROR_UNSUPPORTED_COUPON_VALUE = "12";
    public static final String ERROR_RECORD_NOT_FOUND = "21";
    public static final String ERROR_COUPON_CANNOT_REVOKE = "22";

    /**
     * 错误消息
     */
    public static final String ERROR_MSG_INVALID_CHECKSUM = "Invalid checksum";
    public static final String ERROR_MSG_INVALID_REQUEST_BODY = "Invalid request body";
    public static final String ERROR_MSG_LIMIT_EXCEEDED = "Cannot generate coupon, limit exceeded";
    public static final String ERROR_MSG_UNSUPPORTED_COUPON_VALUE = "Unsupported coupon value";
    public static final String ERROR_MSG_RECORD_NOT_FOUND = "Record not found";
    public static final String ERROR_MSG_COUPON_CANNOT_REVOKE = "Coupon cannot be revoked";
}
