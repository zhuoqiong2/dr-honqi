package com.dr.honqi.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.honqi.service.entity.admin.SysPermission;

import java.util.List;

public interface SysPermissionService extends IService<SysPermission> {

    List<SysPermission> getPermissionsByUserId(Long userId);

    List<SysPermission> getPermissionsByRoleId(Long roleId);

    List<String> getPermissionCodesByUserId(Long userId);
}
