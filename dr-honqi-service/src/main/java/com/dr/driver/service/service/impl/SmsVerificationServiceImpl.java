package com.dr.driver.service.service.impl;

import com.dr.driver.common.common.constant.BusinessConstant;
import com.dr.driver.common.common.constant.RedisKeyConstant;
import com.dr.driver.common.common.constant.SmsApiConstants;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.common.common.enums.SmsTypeEnum;
import com.dr.driver.common.common.exception.BusinessException;
import com.dr.driver.common.common.util.IpUtil;
import com.dr.driver.common.common.util.SmsUtil;
import com.dr.driver.common.common.util.ValidationUtil;
import com.dr.driver.service.entity.SmsVerification;
import com.dr.driver.service.mapper.SmsVerificationMapper;
import com.dr.driver.service.service.SmsVerificationService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

/**
 * <p>
 * 短信验证码记录表（含国家/地区代码） 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-06
 */
@Slf4j
@Service
public class SmsVerificationServiceImpl extends ServiceImpl<SmsVerificationMapper, SmsVerification> implements SmsVerificationService {

    private final SmsVerificationMapper smsVerificationMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final SmsUtil smsUtil;

    public SmsVerificationServiceImpl(
            SmsVerificationMapper smsVerificationMapper,
            @Qualifier("appRedisTemplate") RedisTemplate<String, Object> redisTemplate,
            SmsUtil smsUtil) {
        this.smsVerificationMapper = smsVerificationMapper;
        this.redisTemplate = redisTemplate;
        this.smsUtil = smsUtil;
    }

    @Override
    public String sendSmsCode(String countryCode, String phone, String type) {
        // 提前定义fullPhoneForKey，避免catch块中未定义
        String fullPhoneForKey = (countryCode != null ? countryCode : "") + phone;

        try {
            // 验证手机号
            ValidationUtil.validatePhone(phone);

            // 验证验证码类型
            if (!SmsTypeEnum.isValid(type)) {
                log.error("验证码类型错误,手机类型:{}", type);
                return "验证码类型错误";
            }

            // 获取客户端IP
            String clientIp = getClientIp();

            // 1. 检查IP限流（每IP每分钟最多10条）
            String ipCountKey = String.format(RedisKeyConstant.SMS_IP_COUNT_KEY, clientIp, getCurrentMinute());
            Long ipCount = redisTemplate.opsForValue().increment(ipCountKey);
            if (ipCount != null && ipCount == 1) {
                redisTemplate.expire(ipCountKey, 1, TimeUnit.MINUTES);
            }
            if (ipCount != null && ipCount > BusinessConstant.SMS_IP_LIMIT_PER_MINUTE) {
                log.error("IP发送过于频繁, ip:{}, count:{}", clientIp, ipCount);
                return "请求过于频繁，请稍后再试";
            }

            // 2. 检查手机号每日次数限制（每天最多20条），key包含countryCode
            String phoneCountKey = String.format(RedisKeyConstant.SMS_COUNT_KEY, fullPhoneForKey, getCurrentDate());
            Long phoneCount = redisTemplate.opsForValue().increment(phoneCountKey);
            if (phoneCount != null && phoneCount == 1) {
                redisTemplate.expire(phoneCountKey, 24, TimeUnit.HOURS);
            }
            if (phoneCount != null && phoneCount > BusinessConstant.SMS_PHONE_LIMIT_PER_DAY) {
                log.error("手机号发送次数超限, phone:{}, count:{}", fullPhoneForKey, phoneCount);
                return "今日发送次数已超限，请明天再试";
            }

            // 3. 检查是否被错误锁定
            String errorCountKey = String.format(RedisKeyConstant.SMS_ERROR_COUNT_KEY, fullPhoneForKey, type);
            Integer errorCount = (Integer) redisTemplate.opsForValue().get(errorCountKey);
            if (errorCount != null && errorCount >= BusinessConstant.SMS_MAX_ERROR_COUNT) {
                log.error("手机号已被锁定, phone:{}, errorCount:{}", fullPhoneForKey, errorCount);
                return "验证码错误次数过多，请30分钟后再试";
            }

            // 4. 检查1分钟内不重复发送（key包含countryCode）
            String redisKey = String.format(RedisKeyConstant.SMS_CODE_KEY, fullPhoneForKey, type);
            if (Boolean.TRUE.equals(redisTemplate.hasKey(redisKey))) {
                log.error("验证码发送过于频繁,手机号:{}", fullPhoneForKey);
                return "验证码发送过于频繁，请稍后再试";
            }

            // 生成验证码
            String code = smsUtil.generateCode();

            // 拼接手机号（加上国家区号）
            String fullPhone = countryCode + phone;

            // 根据类型获取对应的模板ID
            String templateId = getTemplateId(type);

            // 发送短信
            smsUtil.sendSms(fullPhone, code, templateId, BusinessConstant.SMS_CODE_EXPIRE_MINUTES);

            // 存入Redis（5分钟过期）
            redisTemplate.opsForValue().set(
                    redisKey,
                    code,
                    BusinessConstant.SMS_CODE_EXPIRE_MINUTES,
                    TimeUnit.MINUTES
            );

            // 记录到数据库
            SmsVerification verification = new SmsVerification();
            verification.setCountryCode(countryCode);
            verification.setVerificationCode(code);
            verification.setSmsType(type);
            verification.setExpireTime(BusinessConstant.SMS_CODE_EXPIRE_MINUTES);
            verification.setPhone(phone);
            verification.setCreateTime(LocalDateTime.now());
            verification.setUpdateTime(LocalDateTime.now());
            verification.setSendPlatform("1");
            smsVerificationMapper.insert(verification);

            log.info("短信验证码发送成功, phone:{}, type:{}, ip:{}", fullPhoneForKey, type, clientIp);
            return null;
        } catch (Exception e) {
            log.error("发送短信验证码失败: phone={}, type={}, error={}", fullPhoneForKey, type, e.getMessage(), e);
            return "短信发送失败: " + e.getMessage();
        }
    }

    /**
     * 根据类型获取短信模板ID
     */
    private String getTemplateId(String type) {
        switch (type.toLowerCase()) {
            case "register":
                return SmsApiConstants.TEMPLATE_ID_REGISTER;
            case "login":
                return SmsApiConstants.TEMPLATE_ID_LOGIN;
            case "resetpwd":
                return SmsApiConstants.TEMPLATE_ID_RESET_PWD;
            default:
                return SmsApiConstants.TEMPLATE_ID_LOGIN;
        }
    }

    /**
     * 获取客户端IP地址
     */
    private String getClientIp() {
        try {
            HttpServletRequest request = getRequest();
            if (request == null) {
                return "unknown";
            }
            return IpUtil.getClientIp(request);
        } catch (Exception e) {
            return "unknown";
        }
    }

    /**
     * 获取当前请求
     */
    private HttpServletRequest getRequest() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            return attributes != null ? attributes.getRequest() : null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取当前日期（yyyy-MM-dd）
     */
    private String getCurrentDate() {
        return LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }

    /**
     * 获取当前分钟（用于IP限流）
     */
    private String getCurrentMinute() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("HHmm"));
    }
}
