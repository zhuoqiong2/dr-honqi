package com.dr.honqi.service.service;

import com.dr.honqi.common.common.dto.request.admin.AdminLoginRequest;
import com.dr.honqi.common.common.dto.response.admin.AdminLoginResponse;

import javax.servlet.http.HttpServletRequest;

public interface AdminAuthService {

    AdminLoginResponse login(AdminLoginRequest request, HttpServletRequest servletRequest);

    void logout(String token);

    void updatePassword(String token, String oldPassword, String newPassword);

    void updatePasswordByUserId(Long userId, String token, String oldPassword, String newPassword);
}
