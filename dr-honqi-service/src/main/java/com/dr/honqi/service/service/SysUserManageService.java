package com.dr.honqi.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.honqi.common.common.dto.request.admin.UserCreateRequest;
import com.dr.honqi.common.common.dto.request.admin.UserQueryRequest;
import com.dr.honqi.common.common.dto.request.admin.UserUpdateRequest;
import com.dr.honqi.service.entity.admin.SysUser;

import java.util.List;

public interface SysUserManageService extends IService<SysUser> {

    List<SysUser> queryUsers(UserQueryRequest request);

    SysUser createUser(UserCreateRequest request);

    SysUser updateUser(UserUpdateRequest request);

    void deleteUser(Long id);
}
