package com.dr.driver.service.service;

import com.dr.driver.service.entity.SmsVerification;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 短信验证码记录表（含国家/地区代码） 服务类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-06
 */
public interface SmsVerificationService extends IService<SmsVerification> {

    /**
     * 发送短信验证码
     * @return 成功返回null，失败返回错误信息
     */
    String sendSmsCode(String countryCode, String phone, String type);
}
