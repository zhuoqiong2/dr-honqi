package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.common.common.dto.request.admin.UserCreateRequest;
import com.dr.driver.common.common.dto.request.admin.UserQueryRequest;
import com.dr.driver.common.common.dto.request.admin.UserUpdateRequest;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.common.common.exception.BusinessException;
import com.dr.driver.common.common.util.PasswordEncoderUtil;
import com.dr.driver.service.entity.admin.SysUser;
import com.dr.driver.service.entity.admin.SysUserRole;
import com.dr.driver.service.mapper.SysUserMapper;
import com.dr.driver.service.service.SysUserManageService;
import com.dr.driver.service.service.SysUserRoleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SysUserManageServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserManageService {

    private final SysUserRoleService sysUserRoleService;

    @Override
    public List<SysUser> queryUsers(UserQueryRequest request) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        
        if (request.getUsername() != null && !request.getUsername().trim().isEmpty()) {
            wrapper.like(SysUser::getUsername, request.getUsername());
        }
        
        if (request.getRealName() != null && !request.getRealName().trim().isEmpty()) {
            wrapper.like(SysUser::getRealName, request.getRealName());
        }
        
        if (request.getPhone() != null && !request.getPhone().trim().isEmpty()) {
            wrapper.like(SysUser::getPhone, request.getPhone());
        }
        
        if (request.getStatus() != null) {
            wrapper.eq(SysUser::getStatus, request.getStatus());
        }
        
        wrapper.orderByDesc(SysUser::getCreateTime);
        
        return list(wrapper);
    }

    @Override
    @Transactional
    public SysUser createUser(UserCreateRequest request) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getUsername, request.getUsername());
        SysUser existingUser = getOne(wrapper);
        if (existingUser != null) {
            throw new BusinessException(ResultCodeEnum.USERNAME_EXIST);
        }
        
        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(PasswordEncoderUtil.encode(request.getPassword(), ""));
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setStatus(request.getStatus());
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        
        save(user);
        log.info("创建用户成功: {}", user.getUsername());
        
        if (request.getRoleIds() != null && !request.getRoleIds().isEmpty()) {
            for (Long roleId : request.getRoleIds()) {
                SysUserRole userRole = new SysUserRole();
                userRole.setUserId(user.getUserId());
                userRole.setRoleId(roleId);
                sysUserRoleService.save(userRole);
            }
        }
        
        return user;
    }

    @Override
    @Transactional
    public SysUser updateUser(UserUpdateRequest request) {
        SysUser user = getById(request.getId());
        if (user == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR);
        }
        
        if (request.getUsername() != null) {
            LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysUser::getUsername, request.getUsername());
            wrapper.ne(SysUser::getUserId, request.getId());
            SysUser existingUser = getOne(wrapper);
            if (existingUser != null) {
                throw new BusinessException(ResultCodeEnum.USERNAME_EXIST);
            }
            user.setUsername(request.getUsername());
        }
        
        if (request.getPassword() != null) {
            user.setPassword(PasswordEncoderUtil.encode(request.getPassword(), ""));
        }
        if (request.getRealName() != null) {
            user.setRealName(request.getRealName());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }
        if (request.getEmail() != null) {
            user.setEmail(request.getEmail());
        }
        if (request.getStatus() != null) {
            user.setStatus(request.getStatus());
        }
        
        user.setUpdateTime(LocalDateTime.now());
        updateById(user);
        log.info("更新用户成功: {}", user.getUsername());
        
        if (request.getRoleIds() != null) {
            LambdaQueryWrapper<SysUserRole> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysUserRole::getUserId, user.getUserId());
            sysUserRoleService.remove(wrapper);
            
            for (Long roleId : request.getRoleIds()) {
                SysUserRole userRole = new SysUserRole();
                userRole.setUserId(user.getUserId());
                userRole.setRoleId(roleId);
                sysUserRoleService.save(userRole);
            }
        }
        
        return user;
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        SysUser user = getById(id);
        if (user == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR);
        }
        
        LambdaQueryWrapper<SysUserRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUserRole::getUserId, user.getUserId());
        sysUserRoleService.remove(wrapper);
        
        removeById(id);
        log.info("删除用户成功: {}", user.getUsername());
    }
}
