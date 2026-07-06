package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.common.common.dto.request.admin.RoleCreateRequest;
import com.dr.driver.common.common.dto.request.admin.RoleQueryRequest;
import com.dr.driver.common.common.dto.request.admin.RoleUpdateRequest;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.common.common.exception.BusinessException;
import com.dr.driver.service.entity.admin.SysRole;
import com.dr.driver.service.entity.admin.SysRolePermission;
import com.dr.driver.service.mapper.SysRoleMapper;
import com.dr.driver.service.service.SysRoleManageService;
import com.dr.driver.service.service.SysRolePermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SysRoleManageServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements SysRoleManageService {

    private final SysRolePermissionService sysRolePermissionService;

    @Override
    public List<SysRole> queryRoles(RoleQueryRequest request) {
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
        
        if (request.getRoleName() != null && !request.getRoleName().trim().isEmpty()) {
            wrapper.like(SysRole::getRoleName, request.getRoleName());
        }
        
        if (request.getRoleCode() != null && !request.getRoleCode().trim().isEmpty()) {
            wrapper.like(SysRole::getRoleCode, request.getRoleCode());
        }
        
        if (request.getStatus() != null) {
            wrapper.eq(SysRole::getStatus, request.getStatus());
        }
        
        wrapper.orderByAsc(SysRole::getSort);
        
        return list(wrapper);
    }

    @Override
    @Transactional
    public SysRole createRole(RoleCreateRequest request) {
        SysRole role = new SysRole();
        role.setRoleName(request.getRoleName());
        role.setRoleCode(request.getRoleCode());
        role.setDescription(request.getRoleDesc());
        role.setStatus(request.getStatus());
        role.setCreateTime(LocalDateTime.now());
        role.setUpdateTime(LocalDateTime.now());
        
        save(role);
        log.info("创建角色成功: {}", role.getRoleName());
        
        if (request.getPermIds() != null && !request.getPermIds().isEmpty()) {
            for (Long permId : request.getPermIds()) {
                SysRolePermission rolePermission = new SysRolePermission();
                rolePermission.setRoleId(role.getRoleId());
                rolePermission.setPermId(permId);
                sysRolePermissionService.save(rolePermission);
            }
        }
        
        return role;
    }

    @Override
    @Transactional
    public SysRole updateRole(RoleUpdateRequest request) {
        SysRole role = getById(request.getId());
        if (role == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR);
        }
        
        if (request.getRoleName() != null) {
            role.setRoleName(request.getRoleName());
        }
        if (request.getRoleCode() != null) {
            role.setRoleCode(request.getRoleCode());
        }
        if (request.getRoleDesc() != null) {
            role.setDescription(request.getRoleDesc());
        }
        if (request.getStatus() != null) {
            role.setStatus(request.getStatus());
        }
        
        role.setUpdateTime(LocalDateTime.now());
        updateById(role);
        log.info("更新角色成功: {}", role.getRoleName());
        
        if (request.getPermIds() != null) {
            LambdaQueryWrapper<SysRolePermission> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysRolePermission::getRoleId, role.getRoleId());
            sysRolePermissionService.remove(wrapper);
            
            for (Long permId : request.getPermIds()) {
                SysRolePermission rolePermission = new SysRolePermission();
                rolePermission.setRoleId(role.getRoleId());
                rolePermission.setPermId(permId);
                sysRolePermissionService.save(rolePermission);
            }
        }
        
        return role;
    }

    @Override
    @Transactional
    public void deleteRole(Long id) {
        SysRole role = getById(id);
        if (role == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR);
        }
        
        LambdaQueryWrapper<SysRolePermission> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysRolePermission::getRoleId, id);
        sysRolePermissionService.remove(wrapper);
        
        removeById(id);
        log.info("删除角色成功: {}", role.getRoleName());
    }
}
