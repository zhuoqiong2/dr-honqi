package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.common.common.dto.request.admin.UserCreateRequest;
import com.dr.driver.common.common.dto.request.admin.UserQueryRequest;
import com.dr.driver.common.common.dto.request.admin.UserUpdateRequest;
import com.dr.driver.service.entity.admin.SysUser;

import java.util.List;

public interface SysUserManageService extends IService<SysUser> {

    List<SysUser> queryUsers(UserQueryRequest request);

    SysUser createUser(UserCreateRequest request);

    SysUser updateUser(UserUpdateRequest request);

    void deleteUser(Long id);
}
