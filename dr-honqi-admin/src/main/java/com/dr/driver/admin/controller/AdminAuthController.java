package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.AppRateLimit;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.dto.request.admin.AdminLoginRequest;
import com.dr.driver.common.common.dto.request.admin.AdminUpdatePasswordRequest;
import com.dr.driver.common.common.dto.response.admin.AdminLoginResponse;
import com.dr.driver.common.common.dto.response.admin.MenuTreeResponse;
import com.dr.driver.service.entity.admin.SysMenu;
import com.dr.driver.service.service.AdminAuthService;
import com.dr.driver.service.service.SysMenuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/auth")
@Tag(name = "后台管理-认证")
public class AdminAuthController {

    private final AdminAuthService adminAuthService;
    private final SysMenuService sysMenuService;
    private final RedisTemplate<String, Object> redisTemplate;

    public AdminAuthController(
            AdminAuthService adminAuthService,
            SysMenuService sysMenuService,
            @Qualifier("adminRedisTemplate") RedisTemplate<String, Object> redisTemplate) {
        this.adminAuthService = adminAuthService;
        this.sysMenuService = sysMenuService;
        this.redisTemplate = redisTemplate;
    }

    @PostMapping("/login")
    @Operation(summary = "管理员登录")
    @AppRateLimit(type = "ip", maxCount = 5, period = 60)
    public ApiResult<Map<String, Object>> login(@Validated @RequestBody AdminLoginRequest request, HttpServletRequest servletRequest) {
        AdminLoginResponse response = adminAuthService.login(request, servletRequest);
        
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("accessToken", response.getToken());
        resultMap.put("userId", response.getUserId());
        resultMap.put("username", response.getUsername());
        resultMap.put("realName", response.getRealName());
        resultMap.put("roles", response.getRoles());
        resultMap.put("permissions", response.getPermissions());
        
        // 获取用户菜单权限
        List<SysMenu> menus = sysMenuService.getMenusByUserId(response.getUserId());
        List<MenuTreeResponse> menuTree = menus.stream()
                .map(this::convertToMenuTreeResponse)
                .collect(Collectors.toList());
        resultMap.put("menus", menuTree);
        
        return ApiResult.success(resultMap);
    }

    @PostMapping("/logout")
    @Operation(summary = "管理员登出")
    @TokenRequired
    public ApiResult<Object> logout(HttpServletRequest servletRequest) {
        String authHeader = servletRequest.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ApiResult.fail(401, "Token缺失");
        }

        String token = authHeader.substring(7);
        adminAuthService.logout(token);

        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("result", "result:0");
        return ApiResult.success(resultMap);
    }

    @PostMapping("/updatePassword")
    @Operation(summary = "修改密码")
    @TokenRequired
    public ApiResult<Object> updatePassword(@Validated @RequestBody AdminUpdatePasswordRequest request, HttpServletRequest servletRequest) {
        // 从请求头获取token
        String authHeader = servletRequest.getHeader("Authorization");
        if (authHeader == null || authHeader.trim().isEmpty()) {
            return ApiResult.fail(401, "Token缺失");
        }

        // 提取Token，支持Bearer前缀和无前缀
        String token;
        if (authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7).trim();
        } else {
            token = authHeader.trim();
        }

        if (token.isEmpty()) {
            return ApiResult.fail(401, "Token缺失");
        }

        // 自己从token解析userId
        Long userId = getUserIdFromToken(token);
        if (userId == null) {
            return ApiResult.fail(401, "Token无效");
        }

        // 修改密码
        adminAuthService.updatePasswordByUserId(userId, token, request.getOldPassword(), request.getNewPassword());

        // 修改密码成功返回200，前端可提示用户重新登录
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("message", "密码修改成功，请重新登录");
        return ApiResult.success(resultMap);
    }

    @GetMapping("/menus")
    @Operation(summary = "获取菜单树")
    @TokenRequired
    public ApiResult<List<MenuTreeResponse>> getMenus(HttpServletRequest servletRequest) {
        String authHeader = servletRequest.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ApiResult.fail(401, "Token缺失");
        }

        String token = authHeader.substring(7);
        
        Long userId = getUserIdFromToken(token);
        
        List<SysMenu> menus = sysMenuService.getMenusByUserId(userId);
        
        List<MenuTreeResponse> menuTree = menus.stream()
                .map(this::convertToMenuTreeResponse)
                .collect(Collectors.toList());
        
        return ApiResult.success(menuTree);
    }

    private Long getUserIdFromToken(String token) {
        try {
            // 使用JWT库解析更可靠，这里先用简单方式
            String[] parts = token.split("\\.");
            if (parts.length >= 2) {
                // Base64URL解码
                String payload = parts[1];
                // 替换Base64URL特殊字符
                payload = payload.replace('-', '+').replace('_', '/');
                // 补齐padding
                while (payload.length() % 4 != 0) {
                    payload += "=";
                }
                String decoded = new String(java.util.Base64.getDecoder().decode(payload));
                // 解析JSON
                com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                com.fasterxml.jackson.databind.JsonNode node = mapper.readTree(decoded);
                if (node.has("sub")) {
                    String sub = node.get("sub").asText();
                    log.info("从token解析出userId: {}", sub);
                    return Long.parseLong(sub);
                }
            }
            log.warn("无法从token解析userId，token格式不正确");
            return null;
        } catch (Exception e) {
            log.error("解析token失败: {}", e.getMessage());
            return null;
        }
    }

    private MenuTreeResponse convertToMenuTreeResponse(SysMenu menu) {
        MenuTreeResponse response = new MenuTreeResponse();
        response.setMenuId(menu.getMenuId());
        response.setMenuName(menu.getMenuName());
        response.setMenuPath(menu.getMenuPath());
        response.setMenuIcon(menu.getMenuIcon());
        response.setParentId(menu.getParentId());
        response.setSort(menu.getSort());
        response.setIsShow(menu.getIsShow());
        
        if (menu.getChildren() != null && !menu.getChildren().isEmpty()) {
            response.setChildren(menu.getChildren().stream()
                    .map(this::convertToMenuTreeResponse)
                    .collect(Collectors.toList()));
        }
        
        return response;
    }
}
