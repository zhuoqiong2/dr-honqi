package com.dr.driver.service.service.impl;

import com.dr.driver.common.common.config.AdminJwtConfig;
import com.dr.driver.common.common.dto.request.admin.AdminLoginRequest;
import com.dr.driver.common.common.dto.response.admin.AdminLoginResponse;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.common.common.exception.BusinessException;
import com.dr.driver.common.common.util.IpUtil;
import com.dr.driver.common.common.util.PasswordEncoderUtil;
import com.dr.driver.common.common.util.RateLimiterUtil;
import com.dr.driver.service.entity.admin.SysPermission;
import com.dr.driver.service.entity.admin.SysRole;
import com.dr.driver.service.entity.admin.SysUser;
import com.dr.driver.service.entity.admin.SysMenu;
import com.dr.driver.service.service.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AdminAuthServiceImpl implements AdminAuthService {

    private final SysUserService sysUserService;
    private final SysRoleService sysRoleService;
    private final SysPermissionService sysPermissionService;
    private final SysMenuService sysMenuService;
    private final AdminJwtConfig jwtConfig;
    private final RedisTemplate<String, Object> adminRedisTemplate;
    private final RateLimiterUtil rateLimiterUtil;

    public AdminAuthServiceImpl(
            SysUserService sysUserService,
            SysRoleService sysRoleService,
            SysPermissionService sysPermissionService,
            SysMenuService sysMenuService,
            AdminJwtConfig jwtConfig,
            @Qualifier("adminRedisTemplate") RedisTemplate<String, Object> adminRedisTemplate,
            RateLimiterUtil rateLimiterUtil) {
        this.sysUserService = sysUserService;
        this.sysRoleService = sysRoleService;
        this.sysPermissionService = sysPermissionService;
        this.sysMenuService = sysMenuService;
        this.jwtConfig = jwtConfig;
        this.adminRedisTemplate = adminRedisTemplate;
        this.rateLimiterUtil = rateLimiterUtil;
    }

    @Override
    @Transactional(timeout = 30)
    public AdminLoginResponse login(AdminLoginRequest request, HttpServletRequest servletRequest) {
        String ip = IpUtil.getClientIp(servletRequest);
        
        rateLimiterUtil.checkByIp(ip, 5, 60);

        SysUser user = sysUserService.getByUsername(request.getUsername());
        if (user == null) {
            throw new BusinessException(ResultCodeEnum.USER_NOT_FOUND);
        }

        if (user.getStatus() == 0) {
            throw new BusinessException(ResultCodeEnum.ACCOUNT_FORBIDDEN);
        }

        log.debug("密码验证开始: 用户名={}, 输入密码={}, 数据库密码={}", request.getUsername(), request.getPassword(), user.getPassword());

        // 验证密码
        if (!PasswordEncoderUtil.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCodeEnum.PASSWORD_ERROR);
        }

        sysUserService.updateLastLogin(user.getUserId(), ip);

        String token = jwtConfig.createToken(user.getUserId(), user.getUsername());

        // 存储token到Redis，带用户类型标记（过期时间与JWT保持一致）
        String tokenKey = "admin:token:" + token;
        Integer userType = user.getUserType() != null ? user.getUserType() : 1;
        String tokenValue = userType.toString();
        long tokenExpireSeconds = jwtConfig.getAccessTokenExpireTime() / 1000;
        try {
            adminRedisTemplate.opsForValue().set(tokenKey, tokenValue, tokenExpireSeconds);
            log.info("Token存储成功: 键={}, 值={}, 过期时间={}秒", tokenKey, tokenValue, tokenExpireSeconds);
        } catch (Exception e) {
            log.error("Token存储失败: {}", e.getMessage(), e);
        }

        List<SysRole> roles = sysRoleService.getRolesByUserId(user.getUserId());
        List<String> roleCodes = roles.stream()
                .map(SysRole::getRoleCode)
                .collect(Collectors.toList());

        List<SysPermission> permissions = sysPermissionService.getPermissionsByUserId(user.getUserId());
        List<String> permCodes = permissions.stream()
                .map(SysPermission::getPermCode)
                .collect(Collectors.toList());

        log.info("权限数据加载成功: 用户ID={}, 权限数量={}", user.getUserId(), permCodes.size());

        // 存储权限到Redis
        String permissionKey = "admin:permissions:" + user.getUserId();
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            String permJson = objectMapper.writeValueAsString(permCodes);
            adminRedisTemplate.opsForValue().set(permissionKey, permJson, 2 * 24 * 60 * 60);
            log.info("权限存储成功: 键={}, 值长度={}", permissionKey, permJson.length());
        } catch (Exception e) {
            log.error("权限存储失败: {}", e.getMessage(), e);
        }

        // 获取用户菜单（已经在getMenusByUserId方法中构建了菜单树）
        List<SysMenu> menuTree = sysMenuService.getMenusByUserId(user.getUserId());
        
        // 打印菜单数据，验证是否正确加载
        log.debug("构建后的菜单树数量: {}", menuTree.size());
        
        // 打印第一个菜单的详细信息，验证菜单数据是否正确
        if (!menuTree.isEmpty()) {
            SysMenu firstMenu = menuTree.get(0);
            log.debug("第一个菜单: 名称={}, 路径={}, 图标={}", firstMenu.getMenuName(), firstMenu.getMenuPath(), firstMenu.getMenuIcon());
            
            // 打印第一个菜单的子菜单数量，验证菜单树是否正确构建
            if (firstMenu.getChildren() != null) {
                log.debug("第一个菜单的子菜单数量: {}", firstMenu.getChildren().size());
            }
        }

        AdminLoginResponse response = new AdminLoginResponse();
        response.setUserId(user.getUserId());
        response.setUsername(user.getUsername());
        response.setRealName(user.getRealName());
        response.setToken(token);
        response.setRoles(roleCodes);
        response.setPermissions(permCodes);
        response.setMenus(menuTree);
        
        // 打印响应对象中的菜单数据，验证是否正确设置
        log.debug("响应对象中的菜单数据: {}", response.getMenus());

        return response;
    }

    @Override
    public void logout(String token) {
        // 从Redis中删除token
        String tokenKey = "admin:token:" + token;
        String userIdStr = (String) adminRedisTemplate.opsForValue().get(tokenKey);
        adminRedisTemplate.delete(tokenKey);

        // 删除权限缓存
        if (userIdStr != null) {
            String permissionKey = "admin:permissions:" + userIdStr;
            adminRedisTemplate.delete(permissionKey);
            log.info("管理员登出成功，Token和权限已从Redis删除: {}", token);
        } else {
            log.info("管理员登出成功，Token已从Redis删除: {}", token);
        }
    }

    @Override
    @Transactional(timeout = 30)
    public void updatePassword(String token, String oldPassword, String newPassword) {
        // 从Redis中获取用户ID
        String tokenKey = "admin:token:" + token;
        String userIdStr = (String) adminRedisTemplate.opsForValue().get(tokenKey);
        
        if (userIdStr == null) {
            throw new BusinessException(ResultCodeEnum.TOKEN_INVALID_OR_EXPIRED);
        }

        Long userId = Long.parseLong(userIdStr);
        SysUser user = sysUserService.getById(userId);
        
        if (user == null) {
            throw new BusinessException(ResultCodeEnum.USER_NOT_FOUND);
        }

        if (!PasswordEncoderUtil.matches(oldPassword, user.getPassword())) {
            throw new BusinessException(ResultCodeEnum.PASSWORD_ERROR);
        }

        user.setPassword(PasswordEncoderUtil.encode(newPassword, ""));
        user.setUpdateTime(java.time.LocalDateTime.now());
        sysUserService.updateById(user);

        // 修改密码后删除旧token和权限，要求用户重新登录
        adminRedisTemplate.delete(tokenKey);
        String permissionKey = "admin:permissions:" + userId;
        adminRedisTemplate.delete(permissionKey);
        log.info("管理员修改密码成功: {}", user.getUsername());
    }

    @Override
    @Transactional(timeout = 30)
    public void updatePasswordByUserId(Long userId, String token, String oldPassword, String newPassword) {
        SysUser user = sysUserService.getById(userId);

        if (user == null) {
            throw new BusinessException(ResultCodeEnum.USER_NOT_FOUND);
        }

        if (!PasswordEncoderUtil.matches(oldPassword, user.getPassword())) {
            throw new BusinessException(ResultCodeEnum.PASSWORD_ERROR);
        }

        user.setPassword(PasswordEncoderUtil.encode(newPassword, ""));
        user.setUpdateTime(java.time.LocalDateTime.now());
        sysUserService.updateById(user);

        // 修改密码后删除当前token和权限，要求用户重新登录
        if (token != null && !token.isEmpty()) {
            // 清理token可能存在的空白字符
            String cleanToken = token.trim();
            String tokenKey = "admin:token:" + cleanToken;
            log.info("准备删除Redis中的token, key={}, token长度={}", tokenKey, cleanToken.length());
            try {
                Boolean deleted = adminRedisTemplate.delete(tokenKey);
                log.info("token删除结果: {}, 删除返回值={}", tokenKey, deleted);

                // 验证是否真的删除
                Object exists = adminRedisTemplate.opsForValue().get(tokenKey);
                log.info("删除后验证token是否还存在: {}", exists);
            } catch (Exception e) {
                log.error("删除token时发生异常: {}", e.getMessage(), e);
            }
        }
        String permissionKey = "admin:permissions:" + userId;
        log.info("准备删除Redis中的permissions, key={}", permissionKey);
        try {
            Boolean permDeleted = adminRedisTemplate.delete(permissionKey);
            log.info("permissions删除结果: {}, 删除返回值={}", permissionKey, permDeleted);
        } catch (Exception e) {
            log.error("删除permissions时发生异常: {}", e.getMessage(), e);
        }
        log.info("管理员修改密码成功: {}", user.getUsername());
    }
}
