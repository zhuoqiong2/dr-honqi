package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.dto.request.admin.RoleCreateRequest;
import com.dr.driver.common.common.dto.request.admin.RoleDeleteRequest;
import com.dr.driver.common.common.dto.request.admin.RoleQueryRequest;
import com.dr.driver.common.common.dto.request.admin.RoleUpdateRequest;
import com.dr.driver.service.entity.admin.SysRole;
import com.dr.driver.service.service.SysRoleManageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/role")
@Tag(name = "后台管理-角色管理")
@RequiredArgsConstructor
public class RoleManageController {

    private final SysRoleManageService sysRoleManageService;

    @PostMapping("/list")
    @Operation(summary = "查询角色列表")
    @TokenRequired
    @RequirePermission("role:view")
    public ApiResult<List<SysRole>> list(@Validated @RequestBody RoleQueryRequest request) {
        List<SysRole> roles = sysRoleManageService.queryRoles(request);
        return ApiResult.success(roles);
    }

    @GetMapping("/detail")
    @Operation(summary = "查询角色详情")
    @TokenRequired
    @RequirePermission("role:view")
    public ApiResult<SysRole> detail(@RequestParam Long id) {
        SysRole role = sysRoleManageService.getById(id);
        if (role == null) {
            return ApiResult.fail(400, "参数错误");
        }
        return ApiResult.success(role);
    }

    @PostMapping("/create")
    @Operation(summary = "创建角色")
    @TokenRequired
    @RequirePermission("role:create")
    public ApiResult<SysRole> create(@Validated @RequestBody RoleCreateRequest request) {
        SysRole role = sysRoleManageService.createRole(request);
        return ApiResult.success(role);
    }

    @PostMapping("/update")
    @Operation(summary = "更新角色")
    @TokenRequired
    @RequirePermission("role:edit")
    public ApiResult<SysRole> update(@Validated @RequestBody RoleUpdateRequest request) {
        SysRole role = sysRoleManageService.updateRole(request);
        return ApiResult.success(role);
    }

    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除角色")
    @TokenRequired
    @RequirePermission("role:delete")
    public ApiResult<Object> delete(@Parameter(description = "角色ID") @PathVariable Long id) {
        sysRoleManageService.deleteRole(id);
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("result", "result:0");
        return ApiResult.success(resultMap);
    }
}
