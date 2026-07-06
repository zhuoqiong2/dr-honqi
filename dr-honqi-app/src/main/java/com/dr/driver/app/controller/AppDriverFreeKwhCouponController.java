package com.dr.driver.app.controller;

import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.common.dto.request.app.ExchangeRwbRequest;
import com.dr.driver.common.common.dto.request.app.UseCouponRequest;
import com.dr.driver.service.entity.DriverFreeKwhCoupon;
import com.dr.driver.service.service.DriverFreeKwhCouponService;
import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 司机免费换电优惠券
 */
@Tag(name = "司机免费换电优惠券")
@RestController
@RequestMapping("/coupon")
@RequiredArgsConstructor
@Validated
public class AppDriverFreeKwhCouponController {

    private final DriverFreeKwhCouponService driverFreeKwhCouponService;

    /**
     * 获取当前司机的优惠券列表
     * @param type 类型: 0-未使用, 1-已使用, 2-已过期
     */
    @Operation(summary = "获取当前司机的优惠券列表")
    @GetMapping("/list")
    public AppResult<List<DriverFreeKwhCoupon>> getCouponList(
            @RequestParam(required = false) Integer type) {
        try {
            // 从token中获取司机ID
            Long driverId = AppUserContext.getCurrentUserId();
            if (driverId == null) {
                return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
            }
            List<DriverFreeKwhCoupon> coupons = driverFreeKwhCouponService.getCouponsByDriverIdAndType(driverId, type);
            return AppResult.success(coupons);
        } catch (Exception e) {
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR.getCode(), "获取优惠券列表失败: " + e.getMessage());
        }
    }

    /**
     * RWB兑换优惠券
     * 每人每天只能兑换一次
     * 兑换度数从字典表获取（dict_code: rwb_exchange_kwh）
     */
    @Operation(summary = "RWB兑换优惠券")
    @PostMapping("/exchangeRwb")
    public AppResult<Map<String, Object>> exchangeRwb() {
        try {
            // 从token中获取司机ID
            Long driverId = AppUserContext.getCurrentUserId();
            if (driverId == null) {
                return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
            }

            // 不需要传入参数，使用固定兑换
            Map<String, Object> result = driverFreeKwhCouponService.exchangeRwb(driverId);
            boolean success = (boolean) result.getOrDefault("success", false);

            if (success) {
                return AppResult.success(result);
            } else {
                String message = (String) result.getOrDefault("message", "兑换失败");
                return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), message);
            }
        } catch (Exception e) {
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR.getCode(), "RWB兑换失败: " + e.getMessage());
        }
    }

    /**
     * 使用优惠券换电
     * @param request 优惠券ID
     */
    @Operation(summary = "使用优惠券换电")
    @PostMapping("/useCoupon")
    public AppResult<Map<String, Object>> useCouponForKwh(@Validated @RequestBody UseCouponRequest request) {
        try {
            // 从token中获取司机ID
            Long driverId = AppUserContext.getCurrentUserId();
            if (driverId == null) {
                return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
            }

            Map<String, Object> result = driverFreeKwhCouponService.useCouponForKwh(driverId, request.getCouponId());
            boolean success = (boolean) result.getOrDefault("success", false);

            if (success) {
                return AppResult.success(result);
            } else {
                String message = (String) result.getOrDefault("message", "使用优惠券失败");
                return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), message);
            }
        } catch (Exception e) {
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR.getCode(), "使用优惠券失败: " + e.getMessage());
        }
    }

}
