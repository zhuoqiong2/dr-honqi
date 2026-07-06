package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.service.entity.SysDict;
import com.dr.driver.service.service.SysDictService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * <p>
 * 系统字典管理
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-28
 */
@Tag(name = "系统字典管理")
@RestController
@RequestMapping("/dict")
@RequiredArgsConstructor
public class SysDictController {

    private final SysDictService sysDictService;

    @GetMapping("/list")
    @Operation(summary = "获取字典列表")
    @TokenRequired
    @RequirePermission("dict:list")
    public ApiResult<List<SysDict>> list() {
        List<SysDict> list = sysDictService.list();
        return ApiResult.success(list);
    }

    @GetMapping("/get/{id}")
    @Operation(summary = "根据ID获取字典")
    @TokenRequired
    @RequirePermission("dict:get")
    public ApiResult<SysDict> get(@PathVariable Long id) {
        SysDict dict = sysDictService.getById(id);
        return ApiResult.success(dict);
    }

    @PostMapping("/save")
    @Operation(summary = "保存字典")
    @TokenRequired
    public ApiResult<Boolean> save(@Valid @RequestBody SysDict dict) {
        boolean result = sysDictService.save(dict);
        return ApiResult.success(result);
    }

    @PutMapping("/update")
    @Operation(summary = "修改字典")
    @TokenRequired
    public ApiResult<Boolean> update(@Valid @RequestBody SysDict dict) {
        boolean result = sysDictService.updateById(dict);
        return ApiResult.success(result);
    }

}
