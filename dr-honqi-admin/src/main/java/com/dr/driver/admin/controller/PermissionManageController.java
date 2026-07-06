package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.dto.request.admin.PermissionCreateRequest;
import com.dr.driver.common.common.dto.request.admin.PermissionDeleteRequest;
import com.dr.driver.common.common.dto.request.admin.PermissionQueryRequest;
import com.dr.driver.common.common.dto.request.admin.PermissionUpdateRequest;
import com.dr.driver.service.entity.admin.SysPermission;
import com.dr.driver.service.service.SysPermissionManageService;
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
@RequestMapping("/permission")
@Tag(name = "后台管理-权限管理")
@RequiredArgsConstructor
public class PermissionManageController {

    private final SysPermissionManageService sysPermissionManageService;

    @PostMapping("/list")
    @Operation(summary = "查询权限列表")
    @TokenRequired
    @RequirePermission("permission:view")
    public ApiResult<List<SysPermission>> list(@Validated @RequestBody PermissionQueryRequest request) {
        List<SysPermission> permissions = sysPermissionManageService.queryPermissions(request);
        return ApiResult.success(permissions);
    }

    @GetMapping("/detail")
    @Operation(summary = "查询权限详情")
    @TokenRequired
    @RequirePermission("permission:view")
    public ApiResult<SysPermission> detail(@RequestParam Long id) {
        SysPermission permission = sysPermissionManageService.getById(id);
        if (permission == null) {
            return ApiResult.fail(400, "参数错误");
        }
        return ApiResult.success(permission);
    }

    @PostMapping("/create")
    @Operation(summary = "创建权限")
    @TokenRequired
    public ApiResult<SysPermission> create(@Validated @RequestBody PermissionCreateRequest request) {
        SysPermission permission = sysPermissionManageService.createPermission(request);
        return ApiResult.success(permission);
    }

    @PostMapping("/update")
    @Operation(summary = "更新权限")
    @TokenRequired
    public ApiResult<SysPermission> update(@Validated @RequestBody PermissionUpdateRequest request) {
        SysPermission permission = sysPermissionManageService.updatePermission(request);
        return ApiResult.success(permission);
    }

    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除权限")
    @TokenRequired
    public ApiResult<Object> delete(@Parameter(description = "权限ID") @PathVariable Long id) {
        sysPermissionManageService.deletePermission(id);
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("result", "result:0");
        return ApiResult.success(resultMap);
    }
}
