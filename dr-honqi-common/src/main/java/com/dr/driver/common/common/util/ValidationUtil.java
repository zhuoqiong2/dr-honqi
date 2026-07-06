package com.dr.driver.common.common.util;

import com.dr.driver.common.common.constant.BusinessConstant;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.common.common.exception.BusinessException;

import java.util.regex.Pattern;

public class ValidationUtil {

    // 匹配：11位大陆号 OR 8位香港号(5/6/9开头)
    // 解释：^ (开始) | (或者) $ (结束)
    // 组1: 1[3-9] + 9位数字
    // 组2: [569] + 7位数字
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(1[3-9]\\d{9}|[569]\\d{7})$");

    // 验证手机号格式
    public static void validatePhone(String phone) {
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR.getCode(), "手机号格式错误，仅支持大陆或香港手机号");
        }
    }

    // 验证密码长度
    public static void validatePassword(String password) {
        if (password == null || password.length() < BusinessConstant.PASSWORD_MIN_LENGTH) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR.getCode(),
                    "密码长度不能少于" + BusinessConstant.PASSWORD_MIN_LENGTH + "位");
        }
    }
}
