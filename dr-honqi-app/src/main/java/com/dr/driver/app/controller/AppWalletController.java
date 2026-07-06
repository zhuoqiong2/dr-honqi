package com.dr.driver.app.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.service.dto.WalletBillDetailRequestDTO;
import com.dr.driver.service.entity.DriverWalletTransactionLog;
import com.dr.driver.service.service.DriverWalletTransactionLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;


import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/wallet")
@Tag(name = "钱包管理")
@RequiredArgsConstructor
public class AppWalletController {

    private final DriverWalletTransactionLogService walletTransactionLogService;

    /**
     * 获取钱包账单明细
     * @param requestDTO 查询参数
     * @return 分页交易日志列表
     */
    @PostMapping("/bill-detail")
    @Operation(summary = "获取钱包账单明细")
    public AppResult<IPage<DriverWalletTransactionLog>> getBillDetail(
            @Validated @RequestBody WalletBillDetailRequestDTO requestDTO) {
        Long driverId = AppUserContext.getCurrentUserId();
        if (driverId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        try {
            // 调用服务层方法查询钱包账单明细
            IPage<DriverWalletTransactionLog> result = walletTransactionLogService.appGetWalletBillDetail(driverId, requestDTO);

            return AppResult.success(result);
        } catch (Exception e) {
            log.error("查询钱包账单明细异常: driverId={}, error={}", driverId, e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 获取交易类型列表
     * @return 交易类型映射
     */
    @GetMapping("/transaction-types")
    @Operation(summary = "获取交易类型列表")
    public AppResult<Map<Integer, String>> getTransactionTypes() {
        Map<Integer, String> types = new HashMap<>();
        types.put(0, "充值");
        types.put(1, "提现");
        types.put(2, "租车");
        types.put(3, "充电");
        types.put(4, "换电");
        types.put(5, "其他");
        return AppResult.success(types);
    }

    /**
     * 获取交易状态列表
     * @return 交易状态映射
     */
    @GetMapping("/transaction-statuses")
    @Operation(summary = "获取交易状态列表")
    public AppResult<Map<Integer, String>> getTransactionStatuses() {
        Map<Integer, String> statuses = new HashMap<>();
        statuses.put(0, "处理中");
        statuses.put(1, "成功");
        statuses.put(2, "失败");
        return AppResult.success(statuses);
    }

}
