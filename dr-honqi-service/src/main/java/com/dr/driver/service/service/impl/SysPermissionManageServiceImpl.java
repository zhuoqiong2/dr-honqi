package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.common.common.dto.request.admin.PermissionCreateRequest;
import com.dr.driver.common.common.dto.request.admin.PermissionQueryRequest;
import com.dr.driver.common.common.dto.request.admin.PermissionUpdateRequest;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.common.common.exception.BusinessException;
import com.dr.driver.service.entity.admin.SysPermission;
import com.dr.driver.service.mapper.SysPermissionMapper;
import com.dr.driver.service.service.SysPermissionManageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SysPermissionManageServiceImpl extends ServiceImpl<SysPermissionMapper, SysPermission> implements SysPermissionManageService {

    @Override
    public List<SysPermission> queryPermissions(PermissionQueryRequest request) {
        LambdaQueryWrapper<SysPermission> wrapper = new LambdaQueryWrapper<>();
        
        if (request.getPermName() != null && !request.getPermName().trim().isEmpty()) {
            wrapper.like(SysPermission::getPermName, request.getPermName());
        }
        
        if (request.getPermCode() != null && !request.getPermCode().trim().isEmpty()) {
            wrapper.like(SysPermission::getPermCode, request.getPermCode());
        }
        
        if (request.getPermType() != null) {
            wrapper.eq(SysPermission::getPermType, request.getPermType());
        }
        
        if (request.getParentId() != null) {
            wrapper.eq(SysPermission::getParentId, request.getParentId());
        }
        
        if (request.getStatus() != null) {
            wrapper.eq(SysPermission::getStatus, request.getStatus());
        }
        
        wrapper.orderByAsc(SysPermission::getSort);
        
        return list(wrapper);
    }

    @Override
    @Transactional
    public SysPermission createPermission(PermissionCreateRequest request) {
        SysPermission permission = new SysPermission();
        permission.setPermName(request.getPermName());
        permission.setPermCode(request.getPermCode());
        permission.setPermType(request.getPermType());
        permission.setParentId(request.getParentId());
        permission.setSort(request.getSort());
        permission.setStatus(request.getStatus());
        permission.setCreateTime(LocalDateTime.now());
        permission.setUpdateTime(LocalDateTime.now());
        
        save(permission);
        log.info("创建权限成功: {}", permission.getPermName());
        
        return permission;
    }

    @Override
    @Transactional
    public SysPermission updatePermission(PermissionUpdateRequest request) {
        SysPermission permission = getById(request.getId());
        if (permission == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR);
        }
        
        if (request.getPermName() != null) {
            permission.setPermName(request.getPermName());
        }
        if (request.getPermCode() != null) {
            permission.setPermCode(request.getPermCode());
        }
        if (request.getPermType() != null) {
            permission.setPermType(request.getPermType());
        }
        if (request.getParentId() != null) {
            permission.setParentId(request.getParentId());
        }
        if (request.getSort() != null) {
            permission.setSort(request.getSort());
        }
        if (request.getStatus() != null) {
            permission.setStatus(request.getStatus());
        }
        
        permission.setUpdateTime(LocalDateTime.now());
        updateById(permission);
        log.info("更新权限成功: {}", permission.getPermName());
        
        return permission;
    }

    @Override
    @Transactional
    public void deletePermission(Long id) {
        SysPermission permission = getById(id);
        if (permission == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR);
        }
        
        LambdaQueryWrapper<SysPermission> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysPermission::getParentId, id);
        long childCount = count(wrapper);
        
        if (childCount > 0) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR);
        }
        
        removeById(id);
        log.info("删除权限成功: {}", permission.getPermName());
    }
}
