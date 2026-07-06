package com.dr.driver.admin.controller.callback;

import com.dr.driver.admin.service.ChargingHubCallbackService;
import com.dr.driver.common.clients.CommonResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * ChargingHub优惠券状态回调接口
 */
@Slf4j
@RestController
@RequestMapping("/callback/coupon")
@RequiredArgsConstructor
public class ChargingHubCouponCallbackController {

    private final ChargingHubCallbackService callbackService;

    /**
     * 优惠券状态变更回调
     */
    @GetMapping("/statusEdit")
    public CommonResponse<String> statusCallback(
            @RequestParam String couponId,
            @RequestParam String referenceId,
            @RequestParam String status,
            @RequestParam Long modifiedTs,
            @RequestParam Long timestamp,
            @RequestParam String checksum) {
        log.info("ChargingHub优惠券状态回调: couponId={}, referenceId={}, status={}, modifiedTs={}, timestamp={}, checksum={}",
                couponId, referenceId, status, modifiedTs, timestamp, checksum);
        return callbackService.handleCouponStatusCallback(couponId, referenceId, status, modifiedTs, timestamp, checksum);
    }
}