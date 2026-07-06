package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.dto.request.admin.UserCreateRequest;
import com.dr.driver.common.common.dto.request.admin.UserDeleteRequest;
import com.dr.driver.common.common.dto.request.admin.UserQueryRequest;
import com.dr.driver.common.common.dto.request.admin.UserUpdateRequest;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.entity.admin.SysUser;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.SysUserManageService;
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
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/user")
@Tag(name = "后台管理-用户管理")
@RequiredArgsConstructor
public class UserManageController {

    private final SysUserManageService sysUserManageService;
    private final DriverUserService driverUserService;

    @GetMapping("/driverList")
    @Operation(summary = "获取司机用户名列表")
    public ApiResult<List<Map<String, Object>>> driverList() {
        List<DriverUser> drivers = driverUserService.list();
        List<Map<String, Object>> result = drivers.stream()
                .map(driver -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", driver.getId());
                    map.put("username", driver.getUsername());
                    return map;
                })
                .collect(Collectors.toList());
        return ApiResult.success(result);
    }

    @PostMapping("/list")
    @Operation(summary = "查询用户列表")
    @TokenRequired
    public ApiResult<List<SysUser>> list(@Validated @RequestBody UserQueryRequest request) {
        List<SysUser> users = sysUserManageService.queryUsers(request);
        return ApiResult.success(users);
    }

    @GetMapping("/detail")
    @Operation(summary = "查询用户详情")
    @TokenRequired
    public ApiResult<SysUser> detail(@RequestParam Long id) {
        SysUser user = sysUserManageService.getById(id);
        if (user == null) {
            return ApiResult.fail(400, "参数错误");
        }
        return ApiResult.success(user);
    }

    @PostMapping("/create")
    @Operation(summary = "创建用户")
    @TokenRequired
    public ApiResult<SysUser> create(@Validated @RequestBody UserCreateRequest request) {
        SysUser user = sysUserManageService.createUser(request);
        return ApiResult.success(user);
    }

    @PostMapping("/update")
    @Operation(summary = "更新用户")
    @TokenRequired
    public ApiResult<SysUser> update(@Validated @RequestBody UserUpdateRequest request) {
        SysUser user = sysUserManageService.updateUser(request);
        return ApiResult.success(user);
    }

    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除用户")
    @TokenRequired
    public ApiResult<Object> delete(@Parameter(description = "用户ID") @PathVariable Long id) {
        sysUserManageService.deleteUser(id);
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("result", "result:0");
        return ApiResult.success(resultMap);
    }
}
