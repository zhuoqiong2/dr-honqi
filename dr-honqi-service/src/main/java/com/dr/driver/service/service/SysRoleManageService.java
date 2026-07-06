package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.common.common.dto.request.admin.RoleCreateRequest;
import com.dr.driver.common.common.dto.request.admin.RoleQueryRequest;
import com.dr.driver.common.common.dto.request.admin.RoleUpdateRequest;
import com.dr.driver.service.entity.admin.SysRole;

import java.util.List;

public interface SysRoleManageService extends IService<SysRole> {

    List<SysRole> queryRoles(RoleQueryRequest request);

    SysRole createRole(RoleCreateRequest request);

    SysRole updateRole(RoleUpdateRequest request);

    void deleteRole(Long id);
}
