package com.dr.driver.common.common.constant;

/**
 * 短信API常量
 */
public class SmsApiConstants {

    // 短信服务基础URL（使用配置文件的值，默认生产环境）
    public static final String BASE_URL = "https://app.dragonrise.io";

    // 发送短信接口
    public static final String SEND_SMS_PATH = "/service/send_sms";

    // 更新FCM Token接口
    public static final String UPDATE_FCM_PATH = "/service/update_fcm";

    // 发送推送通知接口
    public static final String SEND_PUSH_PATH = "/service/send_push";

    // 短信模板ID
    public static final String TEMPLATE_ID_REGISTER = "2930436";      // 注册
    public static final String TEMPLATE_ID_LOGIN = "2930439";         // 登录
    public static final String TEMPLATE_ID_RESET_PWD = "2930438";      // 重置密码

}
