package com.dr.honqi.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.honqi.common.common.dto.request.admin.RoleCreateRequest;
import com.dr.honqi.common.common.dto.request.admin.RoleQueryRequest;
import com.dr.honqi.common.common.dto.request.admin.RoleUpdateRequest;
import com.dr.honqi.service.entity.admin.SysRole;

import java.util.List;

public interface SysRoleManageService extends IService<SysRole> {

    List<SysRole> queryRoles(RoleQueryRequest request);

    SysRole createRole(RoleCreateRequest request);

    SysRole updateRole(RoleUpdateRequest request);

    void deleteRole(Long id);
}
