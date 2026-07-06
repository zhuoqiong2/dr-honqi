package com.dr.driver.service.service;

import com.dr.driver.common.common.dto.request.app.AppRegisterRequest;
import com.dr.driver.common.common.dto.response.app.AppLoginResponse;

import javax.servlet.http.HttpServletRequest;

public interface AppAuthService {



    // 注册
    void register(AppRegisterRequest request);

    // 账号密码登录
    AppLoginResponse loginByPassword(String account, String password, HttpServletRequest request);

    // 手机验证码登录
    AppLoginResponse loginBySmsCode(String countryCode, String phone, String code);

    // 重置密码
    void resetPassword(String countryCode, String phone, String code, String newPassword);

    // 登出
    void logout(Long userId);

    // 注销账号
    void cancelAccount(Long userId);

    // 修改密码
    void changePassword(Long userId, String currentPassword, String newPassword);

    // 刷新token
    AppLoginResponse refreshToken(String refreshToken);
}
