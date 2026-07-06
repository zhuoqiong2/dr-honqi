package com.dr.driver.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.admin.dto.DriverRechargeRecordPageDTO;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.util.PageUtil;
import com.dr.driver.service.entity.DriverRechargeRecord;
import com.dr.driver.service.service.DriverRechargeRecordService;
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
 * 司机充值记录管理
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Tag(name = "司机充值记录管理")
@RestController
@RequestMapping("/recharge")
@RequiredArgsConstructor
public class DriverRechargeRecordController {

    private final DriverRechargeRecordService driverRechargeRecordService;

    /**
     * 分页查询司机充值记录
     */
    @PostMapping("/list")
    @Operation(summary = "分页查询司机充值记录")
    @TokenRequired
    @RequirePermission("payment:recharge:list")
    public ApiResult<IPage<DriverRechargeRecord>> list(@Validated @RequestBody DriverRechargeRecordPageDTO pageDTO) {
        Page<DriverRechargeRecord> pageObject = PageUtil.createPage(pageDTO.getPage(), pageDTO.getPageSize());
        
        // 构建查询条件
        LambdaQueryWrapper<DriverRechargeRecord> queryWrapper = new LambdaQueryWrapper<>();
        
        // 司机ID查询
        if (pageDTO.getDriverId() != null) {
            queryWrapper.eq(DriverRechargeRecord::getDriverId, pageDTO.getDriverId());
        }
        
        // 支付通道编码查询
        if (pageDTO.getChannelCode() != null && !pageDTO.getChannelCode().isEmpty()) {
            queryWrapper.eq(DriverRechargeRecord::getChannelCode, pageDTO.getChannelCode());
        }
        
        // 充值唯一流水号模糊查询
        if (pageDTO.getRechargeNo() != null && !pageDTO.getRechargeNo().isEmpty()) {
            queryWrapper.like(DriverRechargeRecord::getRechargeNo, pageDTO.getRechargeNo());
        }
        
        // 充值交易状态查询
        if (pageDTO.getTradeStatus() != null) {
            queryWrapper.eq(DriverRechargeRecord::getTradeStatus, pageDTO.getTradeStatus());
        }
        
        // 第三方支付平台交易单号模糊查询
        if (pageDTO.getThirdTradeNo() != null && !pageDTO.getThirdTradeNo().isEmpty()) {
            queryWrapper.like(DriverRechargeRecord::getThirdTradeNo, pageDTO.getThirdTradeNo());
        }
        
        // 操作人模糊查询
        if (pageDTO.getOperator() != null && !pageDTO.getOperator().isEmpty()) {
            queryWrapper.like(DriverRechargeRecord::getOperator, pageDTO.getOperator());
        }
        
        // 按创建时间倒序排列
        queryWrapper.orderByDesc(DriverRechargeRecord::getCreateTime);
        
        IPage<DriverRechargeRecord> pageResult = driverRechargeRecordService.page(pageObject, queryWrapper);
        return ApiResult.success(pageResult);
    }

    /**
     * 获取充值交易状态列表
     */
    @GetMapping("/trade-statuses")
    @Operation(summary = "获取充值交易状态列表")
    @TokenRequired
    public ApiResult<Map<Integer, String>> getTradeStatuses() {
        Map<Integer, String> statuses = new HashMap<>();
        statuses.put(0, "待支付");
        statuses.put(1, "充值成功");
        statuses.put(2, "充值失败");
        statuses.put(3, "已取消");
        return ApiResult.success(statuses);
    }
}
