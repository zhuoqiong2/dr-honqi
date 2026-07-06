package com.dr.driver.app.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.dto.request.app.AppNfcClockRequest;
import com.dr.driver.common.common.dto.request.app.AppNfcRecordPageRequest;
import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.common.dto.response.app.NfcRecordResponse;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.service.service.DriverNfcClockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * NFC打卡控制器
 */
@RestController
@RequestMapping("/nfc")
@Tag(name = "NFC打卡")
@RequiredArgsConstructor
public class AppNfcController {

    private final DriverNfcClockService driverNfcClockService;

    @PostMapping("/clock")
    @Operation(summary = "NFC打卡")
    public AppResult<Void> clockIn(@Validated @RequestBody AppNfcClockRequest request) {
        // 获取当前用户ID
        Long driverId = AppUserContext.getCurrentUserId();
        if (driverId == null) {
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        return driverNfcClockService.clockIn(driverId, request);
    }

    @PostMapping("/records")
    @Operation(summary = "查询NFC打卡记录")
    public AppResult<IPage<NfcRecordResponse>> getNfcRecordList(@Validated @RequestBody AppNfcRecordPageRequest request) {
        // 获取当前用户ID
        Long driverId = AppUserContext.getCurrentUserId();
        if (driverId == null) {
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        // 处理分页参数默认值
        int pageNum = request.getPage() == null ? 1 : request.getPage();
        int pageSize = request.getSize() == null ? 10 : request.getSize();

        return driverNfcClockService.getNfcRecordList(driverId, pageNum, pageSize);
    }
}