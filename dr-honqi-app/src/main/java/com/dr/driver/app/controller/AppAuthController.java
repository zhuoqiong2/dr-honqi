package com.dr.driver.app.controller;

import com.dr.driver.common.common.annotation.AppRateLimit;
import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.dto.request.app.*;
import com.dr.driver.common.common.dto.response.app.AppLoginResponse;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.common.common.util.PhoneRegexUtil;
import com.dr.driver.service.service.AppAuthService;
import com.dr.driver.service.service.SmsVerificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/auth")
@Tag(name = "登录注册")
@RequiredArgsConstructor
public class AppAuthController {

    private final AppAuthService authService;
    private final SmsVerificationService smsVerificationService;

    /**
     * 发送短信验证码
     */
    @PostMapping("/sendSmsCode")
    @Operation(summary = "发送短信验证码")
    @AppRateLimit(type = "ip", maxCount = 1, period = 60)
    public AppResult<Object> sendSmsCode(@Validated @RequestBody SendSmsRequest request) {
        if (!PhoneRegexUtil.validate(request.getCountryCode(), request.getPhone())){
            return AppResult.fail(ResultCodeEnum.PHONE_FORMAT_INCORRECT);
        }
        // 发送验证码，返回错误信息
        String errorMsg = smsVerificationService.sendSmsCode(request.getCountryCode(), request.getPhone(), request.getType());
        if (errorMsg == null) {
            return AppResult.success("验证码已发送");
        } else {
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR.getCode(), errorMsg);
        }
    }

    /**
     * 注册
     */
    @PostMapping("/register")
    @Operation(summary = "注册")
    public AppResult<Object> register(@Validated @RequestBody AppRegisterRequest request) {
        if (!PhoneRegexUtil.validate(request.getCountryCode(), request.getPhone())){
            return AppResult.fail(ResultCodeEnum.PHONE_FORMAT_INCORRECT);
        }
        authService.register(request);
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("phone", request.getPhone());
        resultMap.put("username", request.getUsername());
        return AppResult.success(resultMap);
    }

    /**
     * 账号密码登录
     */
    @PostMapping("/loginByPassword")
    @Operation(summary = "账号密码登录")
    public AppResult<AppLoginResponse> loginByPassword(@Validated @RequestBody AppLoginByPwdRequest request, HttpServletRequest servletRequest) {
        AppLoginResponse response = authService.loginByPassword(request.getAccount(), request.getPassword(),servletRequest);
        return AppResult.success(response);
    }

    /**
     * 手机验证码登录
     */
    @PostMapping("/loginBySms")
    @Operation(summary = "手机验证码登录")
    public AppResult<AppLoginResponse> loginBySms(@Validated @RequestBody AppLoginBySmsRequest request) {
        if (!PhoneRegexUtil.validate(request.getCountryCode(), request.getPhone())){
            return AppResult.fail(ResultCodeEnum.PHONE_FORMAT_INCORRECT);
        }
        AppLoginResponse response = authService.loginBySmsCode(request.getCountryCode(), request.getPhone(), request.getCode());
        return AppResult.success(response);
    }

    /**
     * 重置密码
     */
    @PostMapping("/resetPassword")
    @Operation(summary = "重置密码")
    public AppResult<Void> resetPassword(@Validated @RequestBody AppResetPwdRequest request) {
        if (!PhoneRegexUtil.validate(request.getCountryCode(), request.getPhone())){
            return AppResult.fail(ResultCodeEnum.PHONE_FORMAT_INCORRECT);
        }
        authService.resetPassword(request.getCountryCode(), request.getPhone(), request.getCode(), request.getNewPassword());
        return AppResult.success();
    }

    /**
     * 修改密码
     */
    @PostMapping("/changePassword")
    @Operation(summary = "修改密码")
    public AppResult<Void> changePassword(@Validated @RequestBody ChangePasswordRequest request) {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        // 验证新密码和确认密码一致
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "新密码与确认密码不一致");
        }

        try {
            authService.changePassword(userId, request.getCurrentPassword(), request.getNewPassword());
            log.info("用户 {} 修改密码成功", userId);
            return AppResult.success();
        } catch (Exception e) {
            log.error("修改密码失败，userId: {}, 错误: {}", userId, e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 登出
     */
    @PostMapping("/logout")
    @Operation(summary = "登出")
    public AppResult<Void> logout() {
        Long userId = AppUserContext.getCurrentUserId();
        // 即使token无效也返回成功，前端只需调用登出接口即可
        if (userId != null) {
            authService.logout(userId);
        }
        return AppResult.success();
    }

    /**
     * 注销账号
     */
    @PostMapping("/cancelAccount")
    @Operation(summary = "注销账号")
    public AppResult<Void> cancelAccount() {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }
        authService.cancelAccount(userId);
        return AppResult.success();
    }

    /**
     * 刷新token
     */
    @PostMapping("/refreshToken")
    @Operation(summary = "刷新token")
    public AppResult<AppLoginResponse> refreshToken(@Validated @RequestBody RefreshTokenRequest request) {
        AppLoginResponse response = authService.refreshToken(request.getRefreshToken());
        return AppResult.success(response);
    }
}