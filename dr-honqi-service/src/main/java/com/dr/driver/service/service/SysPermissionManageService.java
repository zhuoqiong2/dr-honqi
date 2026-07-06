package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.common.common.dto.request.admin.PermissionCreateRequest;
import com.dr.driver.common.common.dto.request.admin.PermissionQueryRequest;
import com.dr.driver.common.common.dto.request.admin.PermissionUpdateRequest;
import com.dr.driver.service.entity.admin.SysPermission;

import java.util.List;

public interface SysPermissionManageService extends IService<SysPermission> {

    List<SysPermission> queryPermissions(PermissionQueryRequest request);

    SysPermission createPermission(PermissionCreateRequest request);

    SysPermission updatePermission(PermissionUpdateRequest request);

    void deletePermission(Long id);
}
