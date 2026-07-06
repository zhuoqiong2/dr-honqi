package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.admin.SysPermission;

import java.util.List;

public interface SysPermissionService extends IService<SysPermission> {

    List<SysPermission> getPermissionsByUserId(Long userId);

    List<SysPermission> getPermissionsByRoleId(Long roleId);

    List<String> getPermissionCodesByUserId(Long userId);
}
