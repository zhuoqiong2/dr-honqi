package com.dr.driver.admin.controller;

import com.dr.driver.service.entity.DriverFreeKwhCoupon;
import com.dr.driver.service.service.DriverFreeKwhCouponService;
import com.dr.driver.admin.common.ApiResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 司机免费换电优惠券管理
 */
@Tag(name = "司机免费换电优惠券管理")
@RestController
@RequestMapping("/coupon")
@RequiredArgsConstructor
public class DriverFreeKwhCouponController {

    private final DriverFreeKwhCouponService driverFreeKwhCouponService;

    /**
     * 获取优惠券列表
     */
    @Operation(summary = "获取优惠券列表")
    @GetMapping("/list")
    public ApiResult<List<DriverFreeKwhCoupon>> getCouponList() {
        try {
            List<DriverFreeKwhCoupon> coupons = driverFreeKwhCouponService.list();
            return ApiResult.success(coupons);
        } catch (Exception e) {
            return ApiResult.error("获取优惠券列表失败: " + e.getMessage());
        }
    }

    /**
     * 根据司机ID获取优惠券列表
     */
    @Operation(summary = "根据司机ID获取优惠券列表")
    @GetMapping("/list/{driverId}")
    public ApiResult<List<DriverFreeKwhCoupon>> getCouponsByDriverId(@PathVariable Long driverId) {
        try {
            List<DriverFreeKwhCoupon> coupons = driverFreeKwhCouponService.getCouponsByDriverId(driverId);
            return ApiResult.success(coupons);
        } catch (Exception e) {
            return ApiResult.error("获取优惠券列表失败: " + e.getMessage());
        }
    }

    /**
     * 批量创建优惠券
     */
    @Operation(summary = "批量创建优惠券")
    @PostMapping("/batch/create")
    public ApiResult<Boolean> batchCreateCoupons(@RequestBody List<DriverFreeKwhCoupon> coupons) {
        try {
            boolean result = driverFreeKwhCouponService.batchCreateCoupons(coupons);
            return ApiResult.success(result);
        } catch (Exception e) {
            return ApiResult.error("批量创建优惠券失败: " + e.getMessage());
        }
    }

    /**
     * 更新优惠券状态
     */
    @Operation(summary = "更新优惠券状态")
    @PutMapping("/status/{id}/{status}")
    public ApiResult<Boolean> updateCouponStatus(@PathVariable Long id, @PathVariable Integer status) {
        try {
            boolean result = driverFreeKwhCouponService.updateCouponStatus(id, status);
            return ApiResult.success(result);
        } catch (Exception e) {
            return ApiResult.error("更新优惠券状态失败: " + e.getMessage());
        }
    }

}
