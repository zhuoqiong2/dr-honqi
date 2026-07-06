package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.admin.dto.DriverPageDTO;
import com.dr.driver.admin.dto.DriverUpdateDTO;
import com.dr.driver.common.common.util.PageUtil;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.service.DriverUserService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
@RequestMapping("/driver")
@Tag(name = "后台管理-司机管理")
@RequiredArgsConstructor
public class DriverManageController {

    private final DriverUserService driverUserService;

    @PostMapping("/list")
    @Operation(summary = "查询司机列表")
    @TokenRequired
    @RequirePermission("business:driver:list")
    public ApiResult<IPage<DriverUser>> list(@Validated @RequestBody DriverPageDTO pageDTO) {
        Page<DriverUser> pageObject = PageUtil.createPage(pageDTO.getPage(), pageDTO.getPageSize());

        // 构建查询条件
        LambdaQueryWrapper<DriverUser> queryWrapper = new LambdaQueryWrapper<>();

        // 用户名模糊查询
        if (pageDTO.getUsername() != null && !pageDTO.getUsername().isEmpty()) {
            queryWrapper.like(DriverUser::getUsername, pageDTO.getUsername());
        }

        // 昵称模糊查询
        if (pageDTO.getNickName() != null && !pageDTO.getNickName().isEmpty()) {
            queryWrapper.like(DriverUser::getNickName, pageDTO.getNickName());
        }

        // 司机手机号模糊查询
        if (pageDTO.getPhoneNumber() != null && !pageDTO.getPhoneNumber().isEmpty()) {
            queryWrapper.like(DriverUser::getPhone, pageDTO.getPhoneNumber());
        }

        // 账号状态精确查询
        if (pageDTO.getAccountStatus() != null) {
            queryWrapper.eq(DriverUser::getAccountStatus, pageDTO.getAccountStatus());
        }

        // 登录状态精确查询
        if (pageDTO.getLoginStatus() != null) {
            queryWrapper.eq(DriverUser::getLoginStatus, pageDTO.getLoginStatus());
        }


        // 是否人脸识别通过精确查询
        if (pageDTO.getFaceVerified() != null) {
            queryWrapper.eq(DriverUser::getFaceVerified, pageDTO.getFaceVerified());
        }

        // 司机状态（用于逻辑删除等）
        // isDeleted字段在DriverUser实体中不存在，暂不启用

        // 创建时间区间查询
        if (pageDTO.getCreateTimeStart() != null) {
            queryWrapper.ge(DriverUser::getCreateTime, pageDTO.getCreateTimeStart());
        }
        if (pageDTO.getCreateTimeEnd() != null) {
            queryWrapper.le(DriverUser::getCreateTime, pageDTO.getCreateTimeEnd());
        }

        // RWB余额区间查询
        if (pageDTO.getRwbBalanceMin() != null) {
            queryWrapper.ge(DriverUser::getRwbBalance, pageDTO.getRwbBalanceMin());
        }
        if (pageDTO.getRwbBalanceMax() != null) {
            queryWrapper.le(DriverUser::getRwbBalance, pageDTO.getRwbBalanceMax());
        }

        // RWB使用余额区间查询
        if (pageDTO.getRwbUsedBalanceMin() != null) {
            queryWrapper.ge(DriverUser::getRwbUsedBalance, pageDTO.getRwbUsedBalanceMin());
        }
        if (pageDTO.getRwbUsedBalanceMax() != null) {
            queryWrapper.le(DriverUser::getRwbUsedBalance, pageDTO.getRwbUsedBalanceMax());
        }

        // 按创建时间倒序
        queryWrapper.orderByDesc(DriverUser::getCreateTime);

        IPage<DriverUser> pageResult = driverUserService.page(pageObject, queryWrapper);
        return ApiResult.success(pageResult);
    }

    @GetMapping("/detail")
    @Operation(summary = "查询司机详情")
    @TokenRequired
    @RequirePermission("business:driver:list")
    public ApiResult<DriverUser> detail(@RequestParam String authId) {
        DriverUser driverUser = driverUserService.getById(authId);
        if (driverUser == null) {
            return ApiResult.fail(400, "司机不存在");
        }
        return ApiResult.success(driverUser);
    }


    @PostMapping("/update")
    @Operation(summary = "更新司机")
    @TokenRequired
    @RequirePermission("driver:update")
    public ApiResult<DriverUser> update(@Validated @RequestBody DriverUpdateDTO driverUpdateDTO) {
        DriverUser driverUser = new DriverUser();
        driverUser.setId(driverUpdateDTO.getId());
        driverUser.setAccountStatus(driverUpdateDTO.getAccountStatus());
        driverUser.setLoginStatus(driverUpdateDTO.getLoginStatus());
        boolean success = driverUserService.updateById(driverUser);
        if (!success) {
            return ApiResult.fail(400, "更新失败");
        }
        return ApiResult.success(driverUser);
    }
}
