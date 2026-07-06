package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.dto.request.admin.MenuCreateRequest;
import com.dr.driver.common.common.dto.request.admin.MenuDeleteRequest;
import com.dr.driver.common.common.dto.request.admin.MenuQueryRequest;
import com.dr.driver.common.common.dto.request.admin.MenuUpdateRequest;
import com.dr.driver.common.common.dto.response.admin.MenuTreeResponse;
import com.dr.driver.service.entity.admin.SysMenu;
import com.dr.driver.service.service.SysMenuManageService;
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
@RequestMapping("/menu")
@Tag(name = "后台管理-菜单管理")
@RequiredArgsConstructor
public class MenuManageController {

    private final SysMenuManageService sysMenuManageService;

    @PostMapping("/list")
    @Operation(summary = "查询菜单列表")
    @TokenRequired
    @RequirePermission("menu:view")
    public ApiResult<List<MenuTreeResponse>> list(@Validated @RequestBody MenuQueryRequest request) {
        List<SysMenu> menus = sysMenuManageService.queryMenus(request);
        List<MenuTreeResponse> menuTree = menus.stream()
                .map(this::convertToMenuTreeResponse)
                .collect(Collectors.toList());
        return ApiResult.success(menuTree);
    }

    @GetMapping("/detail")
    @Operation(summary = "查询菜单详情")
    @TokenRequired
    @RequirePermission("menu:view")
    public ApiResult<MenuTreeResponse> detail(@RequestParam Long menuId) {
        SysMenu menu = sysMenuManageService.getById(menuId);
        if (menu == null) {
            return ApiResult.fail(400, "参数错误");
        }
        return ApiResult.success(convertToMenuTreeResponse(menu));
    }

    @PostMapping("/create")
    @Operation(summary = "创建菜单")
    @TokenRequired
    @RequirePermission("menu:create")
    public ApiResult<MenuTreeResponse> create(@Validated @RequestBody MenuCreateRequest request) {
        SysMenu menu = sysMenuManageService.createMenu(request);
        return ApiResult.success(convertToMenuTreeResponse(menu));
    }

    @PostMapping("/update")
    @Operation(summary = "更新菜单")
    @TokenRequired
    @RequirePermission("menu:edit")
    public ApiResult<MenuTreeResponse> update(@Validated @RequestBody MenuUpdateRequest request) {
        SysMenu menu = sysMenuManageService.updateMenu(request);
        return ApiResult.success(convertToMenuTreeResponse(menu));
    }

    @DeleteMapping("/delete/{menuId}")
    @Operation(summary = "删除菜单")
    @TokenRequired
    @RequirePermission("menu:delete")
    public ApiResult<Object> delete(@Parameter(description = "菜单ID") @PathVariable Long menuId) {
        sysMenuManageService.deleteMenu(menuId);
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("result", "result:0");
        return ApiResult.success(resultMap);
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
        return response;
    }
}
