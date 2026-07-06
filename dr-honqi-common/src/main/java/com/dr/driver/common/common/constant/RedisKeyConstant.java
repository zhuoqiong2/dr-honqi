package com.dr.driver.common.common.constant;

public class RedisKeyConstant {
    // 短信验证码：sms:code:手机号:类型
    public static final String SMS_CODE_KEY = "sms:code:%s:%s";

    // 短信发送次数限制（按手机号+日期）：sms:count:手机号:日期
    public static final String SMS_COUNT_KEY = "sms:count:%s:%s";

    // IP发送次数限制（按IP+分钟）：sms:ip:ip地址:分钟
    public static final String SMS_IP_COUNT_KEY = "sms:ip:%s:%s";

    // 验证码错误次数（按手机号+类型）：sms:error:手机号:类型
    public static final String SMS_ERROR_COUNT_KEY = "sms:error:%s:%s";

    // JWT黑名单（注销的token）：jwt:blacklist:token
    public static final String JWT_BLACKLIST_KEY = "jwt:blacklist:%s";

    // APP用户token（登录验证）：app:user:token:用户ID
    public static final String APP_USER_TOKEN_KEY = "app:user:token:%d";

    // APP用户refreshToken：app:user:refreshToken:用户ID
    public static final String APP_USER_REFRESH_TOKEN_KEY = "app:user:refreshToken:%d";

    // BJB商业详情最后Endtime时间：bjb:business:detail:last:endtime:订单编号
    public static final String BJB_BUSINESS_DETAIL_LAST_ENDTIME_KEY = "bjb:business:detail:last:endtime:%s";

    // 历史轨迹数据最后Endtime时间：historical:data:last:endtime:订单编号
    public static final String HISTORICAL_DATA_LAST_ENDTIME_KEY = "historical:data:last:endtime:%s";

    // RWB产出锁：rwb:output:司机ID:日期
    public static final String RWB_OUTPUT_LOCK_KEY = "rwb:output:%d:%s";

    // ChargingHub优惠券状态更新锁：charging:hub:coupon:lock:优惠券ID
    public static final String CHARGING_HUB_COUPON_LOCK_KEY = "charging:hub:coupon:lock:%s";
}