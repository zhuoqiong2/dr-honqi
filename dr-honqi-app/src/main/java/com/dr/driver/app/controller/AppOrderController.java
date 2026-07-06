package com.dr.driver.app.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.dto.PageDTO;
import com.dr.driver.common.common.dto.request.app.AppOrderListRequest;
import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.common.dto.response.app.DriverLatestOrderResponse;
import com.dr.driver.common.common.dto.response.app.DriverOrderListResponse;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.service.entity.DriverVehicleOrderDetail;
import com.dr.driver.service.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 订单管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/order")
@Tag(name = "订单信息")
@RequiredArgsConstructor
public class AppOrderController {

    private final OrderService orderService;

    /**
     * 获取当前司机的订单列表（分页）
     */
    @PostMapping("/orderList")
    @Operation(summary = "获取当前司机的订单列表")
    public AppResult<PageDTO<DriverOrderListResponse>> getCurrentDriverOrders(@RequestBody AppOrderListRequest request) {
        if (request == null) {
            request = new AppOrderListRequest();
        }
        return AppResult.success(orderService.getOrderPageList(request));
    }

    @GetMapping("/orderDetailList")
    @Operation(summary = "获取当前司机订单查询咪表数据")
    public AppResult<List<DriverVehicleOrderDetail>> appByOrderNoFindOrderDetailList(@RequestParam String orderNo) {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }
        return AppResult.success(orderService.appByOrderNoFindOrderDetailList(orderNo));
    }

    /**
     * 获取用户最新的一笔订单
     */
    @GetMapping("/latestOrder")
    @Operation(summary = "获取用户最新的一笔订单")
    public AppResult<DriverLatestOrderResponse> getLatestOrder() {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }
        DriverLatestOrderResponse order = orderService.getLatestOrder(userId);
        return AppResult.success(order);
    }

    /**
     * 根据车牌号获取最后一笔订单
     */
    @GetMapping("/lastOrderByPlate")
    @Operation(summary = "根据车牌号获取最后一笔订单")
    public AppResult<DriverLatestOrderResponse> getLastOrderByPlate(@RequestParam String licensePlate) {
        if (licensePlate == null || licensePlate.isEmpty()) {
            return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "車牌號不能為空");
        }
        DriverLatestOrderResponse order = orderService.getLastOrderByPlate(licensePlate);
        return AppResult.success(order);
    }
}