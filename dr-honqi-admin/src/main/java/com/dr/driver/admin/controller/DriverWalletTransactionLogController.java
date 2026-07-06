package com.dr.driver.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.admin.dto.WalletTransactionLogPageDTO;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.util.PageUtil;
import com.dr.driver.service.entity.DriverWalletTransactionLog;
import com.dr.driver.service.service.DriverWalletTransactionLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * <p>
 * 资金流水记录管理
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Tag(name = "账单明细")
@RestController
@RequestMapping("/wallet/transaction-log")
@RequiredArgsConstructor
public class DriverWalletTransactionLogController {

    private final DriverWalletTransactionLogService driverWalletTransactionLogService;

    /**
     * 分页查询资金流水记录
     */
    @PostMapping("/list")
    @Operation(summary = "账单明细列表")
    @TokenRequired
    @RequirePermission("wallet:transaction:list")
    public ApiResult<IPage<DriverWalletTransactionLog>> list(@Validated @RequestBody WalletTransactionLogPageDTO pageDTO) {
        Page<DriverWalletTransactionLog> pageObject = PageUtil.createPage(pageDTO.getPage(), pageDTO.getPageSize());
        
        // 构建查询条件
        LambdaQueryWrapper<DriverWalletTransactionLog> queryWrapper = new LambdaQueryWrapper<>();
        
        // 司机ID查询
        if (pageDTO.getDriverId() != null) {
            queryWrapper.eq(DriverWalletTransactionLog::getDriverId, pageDTO.getDriverId());
        }
        
        // 交易类型查询
        if (pageDTO.getTransactionType() != null) {
            queryWrapper.eq(DriverWalletTransactionLog::getTransactionType, pageDTO.getTransactionType());
        }
        
        // 交易状态查询
        if (pageDTO.getTransactionStatus() != null) {
            queryWrapper.eq(DriverWalletTransactionLog::getTransactionStatus, pageDTO.getTransactionStatus());
        }
        
        // 充值单号模糊查询
        if (pageDTO.getRechargeNo() != null && !pageDTO.getRechargeNo().isEmpty()) {
            queryWrapper.like(DriverWalletTransactionLog::getRechargeNo, pageDTO.getRechargeNo());
        }
        
        // 备注模糊查询
        if (pageDTO.getRemark() != null && !pageDTO.getRemark().isEmpty()) {
            queryWrapper.like(DriverWalletTransactionLog::getRemark, pageDTO.getRemark());
        }
        
        // 按创建时间倒序排列
        queryWrapper.orderByDesc(DriverWalletTransactionLog::getCreateTime);
        
        IPage<DriverWalletTransactionLog> pageResult = driverWalletTransactionLogService.page(pageObject, queryWrapper);
        return ApiResult.success(pageResult);
    }

    /**
     * 获取交易类型列表
     */
    @GetMapping("/transaction-types")
    @Operation(summary = "账单明细类型列表")
    @TokenRequired
    public ApiResult<Map<Integer, String>> getTransactionTypes() {
        Map<Integer, String> types = new HashMap<>();
        types.put(0, "充值");
        types.put(1, "提现");
        types.put(2, "租车");
        types.put(3, "充电");
        types.put(4, "换电");
        types.put(5, "其他");
        return ApiResult.success(types);
    }

    /**
     * 获取交易状态列表
     */
    @GetMapping("/transaction-statuses")
    @Operation(summary = "账单明细状态列表")
    @TokenRequired
    public ApiResult<Map<Integer, String>> getTransactionStatuses() {
        Map<Integer, String> statuses = new HashMap<>();
        statuses.put(0, "处理中");
        statuses.put(1, "成功");
        statuses.put(2, "失败");
        return ApiResult.success(statuses);
    }
}
