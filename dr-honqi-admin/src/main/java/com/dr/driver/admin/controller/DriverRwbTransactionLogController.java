package com.dr.driver.admin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dr.driver.common.common.dto.DriverRwbTransactionLogPageDTO;
import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.service.entity.DriverRwbTransactionLog;
import com.dr.driver.service.service.DriverRwbTransactionLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import javax.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * RWB账变记录控制器
 */
@RestController
@RequestMapping("/rwbTransactionLog")
@Tag(name = "RWB账变记录管理")
@RequiredArgsConstructor
public class DriverRwbTransactionLogController {

    private final DriverRwbTransactionLogService rwbTransactionLogService;

    @PostMapping("/list")
    @Operation(summary = "查询RWB账变记录列表")
    @TokenRequired
    @RequirePermission("rwb:rwbTransactionLog:list")
    public ApiResult<IPage<DriverRwbTransactionLog>> list(@Valid @RequestBody DriverRwbTransactionLogPageDTO pageDTO) {
        IPage<DriverRwbTransactionLog> pageResult = rwbTransactionLogService.selectPage(pageDTO);
        return ApiResult.success(pageResult);
    }
}