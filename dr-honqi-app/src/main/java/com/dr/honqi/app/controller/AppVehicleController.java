package com.dr.honqi.app.controller;


import com.dr.honqi.common.common.context.AppUserContext;
import com.dr.honqi.common.common.dto.request.app.AppCarRentalPlaceOrderRequest;
import com.dr.honqi.common.common.dto.request.app.AppReturnVehicleRequestDTO;
import com.dr.honqi.common.common.dto.request.app.AppResult;
import com.dr.honqi.common.common.enums.ResultCodeEnum;
import com.dr.honqi.service.dto.RentalPaymentRequestDTO;
import com.dr.honqi.service.dto.RentalPaymentResponseDTO;
import com.dr.honqi.service.entity.VehicleHonqi;
import com.dr.honqi.service.entity.VehicleShop;
import com.dr.honqi.service.service.VehicleHonqiService;
import com.dr.honqi.service.service.VehicleShopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/vehicle")
@Tag(name = "车辆信息")
@RequiredArgsConstructor
public class AppVehicleController {

    private final VehicleHonqiService vehicleService;
    private final VehicleShopService vehicleShopService;

    @GetMapping("/shopList")
    @Operation(summary = "获取启用状态的车行列表")
    public AppResult<List<VehicleShop>> getShopList() {
        List<VehicleShop> shopList = vehicleShopService.lambdaQuery()
                .eq(VehicleShop::getStatus, 1)
                .list();
        log.debug("获取启用状态的车行列表，共{}个车行", shopList.size());
        return AppResult.success(shopList);
    }

    @GetMapping("/vehiclesList")
    @Operation(summary = "通过车行ID查询车辆列表")
    public AppResult<List<VehicleHonqi>> getVehiclesByShopId(
            @Parameter(description = "车行ID") @RequestParam Long shopId) {
        List<VehicleHonqi> vehicleList = vehicleService.getVehicleHonqisByShopId(shopId);
        log.debug("通过车行ID查询车辆列表，车行ID={}，共{}辆车", shopId, vehicleList.size());
        return AppResult.success(vehicleList);
    }


    @PostMapping("/carRentalPlaceOrder")
    @Operation(summary = "下单租车")
    public AppResult<Object> appCarRentalPlaceOrder(@RequestBody AppCarRentalPlaceOrderRequest request) {
        Map<String, Object> map = vehicleService.appCarRentalPlaceOrder(request);
        boolean success = (Boolean) map.getOrDefault("success", false);
        if (success) {
            return AppResult.success(map);
        } else {
            String message = (String) map.getOrDefault("message", "租车下单失败");
            return AppResult.fail(ResultCodeEnum.FAILED_PLACE_RENTAL_ORDER.getCode(),message);
        }
    }

    /**
     * 租车付款
     */
    @PostMapping("/rental/pay")
    @Operation(summary = "租车付款")
    public AppResult<RentalPaymentResponseDTO> rentalPay(@RequestBody RentalPaymentRequestDTO requestDTO) {
        log.info("租车付款请求: {}", requestDTO);

        try {
            RentalPaymentResponseDTO response = vehicleService.rentalPay(requestDTO);
            return AppResult.success(response);
        } catch (Exception e) {
            log.error("租车付款失败: {}", e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 还车
     */
    @PostMapping("/return")
    @Operation(summary = "还车")
    public AppResult<Object> returnVehicle(@Validated @RequestBody AppReturnVehicleRequestDTO requestDTO) {
        log.info("还车请求: {}", requestDTO);

        Long driverId = AppUserContext.getCurrentUserId();
        if (driverId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        try {
            boolean success = vehicleService.returnVehicleHonqi(
                    requestDTO.getOrderNo(),
                    driverId,
                    requestDTO.getVehicleId(),
                    requestDTO.getReturnShopId()
            );
            if (success) {
                return AppResult.success("还车成功");
            } else {
                return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR.getCode(), "还车失败");
            }
        } catch (RuntimeException e) {
            log.error("还车失败: {}", e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("还车异常: {}", e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }


}
