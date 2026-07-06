package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.entity.admin.SysPermission;
import com.dr.driver.service.entity.admin.SysRolePermission;
import com.dr.driver.service.entity.admin.SysUserRole;
import com.dr.driver.service.mapper.SysPermissionMapper;
import com.dr.driver.service.service.SysPermissionService;
import com.dr.driver.service.service.SysRolePermissionService;
import com.dr.driver.service.service.SysUserRoleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SysPermissionServiceImpl extends ServiceImpl<SysPermissionMapper, SysPermission> implements SysPermissionService {

    private final SysUserRoleService sysUserRoleService;
    private final SysRolePermissionService sysRolePermissionService;

    @Override
    @Cacheable(value = "permissions", key = "#userId", unless = "#result == null || #result.isEmpty()")
    public List<SysPermission> getPermissionsByUserId(Long userId) {
        List<SysUserRole> userRoles = sysUserRoleService.lambdaQuery()
                .eq(SysUserRole::getUserId, userId)
                .list();

        List<Long> roleIds = userRoles.stream()
                .map(SysUserRole::getRoleId)
                .collect(Collectors.toList());

        if (roleIds.isEmpty()) {
            return Collections.emptyList();
        }

        List<SysRolePermission> rolePermissions = sysRolePermissionService.lambdaQuery()
                .in(SysRolePermission::getRoleId, roleIds)
                .list();

        List<Long> permIds = rolePermissions.stream()
                .map(SysRolePermission::getPermId)
                .distinct()
                .collect(Collectors.toList());

        if (permIds.isEmpty()) {
            return Collections.emptyList();
        }

        return lambdaQuery()
                .in(SysPermission::getId, permIds)
                .eq(SysPermission::getStatus, 1)
                .list();
    }

    @Override
    @Cacheable(value = "permissions", key = "'role:' + #roleId", unless = "#result == null || #result.isEmpty()")
    public List<SysPermission> getPermissionsByRoleId(Long roleId) {
        List<SysRolePermission> rolePermissions = sysRolePermissionService.lambdaQuery()
                .eq(SysRolePermission::getRoleId, roleId)
                .list();

        List<Long> permIds = rolePermissions.stream()
                .map(SysRolePermission::getPermId)
                .collect(Collectors.toList());

        if (permIds.isEmpty()) {
            return Collections.emptyList();
        }

        return lambdaQuery()
                .in(SysPermission::getId, permIds)
                .eq(SysPermission::getStatus, 1)
                .list();
    }

    @Override
    @Cacheable(value = "permissionCodes", key = "#userId", unless = "#result == null || #result.isEmpty()")
    public List<String> getPermissionCodesByUserId(Long userId) {
        List<SysPermission> permissions = getPermissionsByUserId(userId);
        return permissions.stream()
                .map(SysPermission::getPermCode)
                .collect(Collectors.toList());
    }
}
