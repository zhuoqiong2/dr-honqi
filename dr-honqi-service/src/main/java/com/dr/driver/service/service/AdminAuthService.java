package com.dr.driver.service.service;

import com.dr.driver.common.common.dto.request.admin.AdminLoginRequest;
import com.dr.driver.common.common.dto.response.admin.AdminLoginResponse;

import javax.servlet.http.HttpServletRequest;

public interface AdminAuthService {

    AdminLoginResponse login(AdminLoginRequest request, HttpServletRequest servletRequest);

    void logout(String token);

    void updatePassword(String token, String oldPassword, String newPassword);

    void updatePasswordByUserId(Long userId, String token, String oldPassword, String newPassword);
}
