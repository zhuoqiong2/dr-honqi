package com.dr.driver.admin.controller;

import com.alibaba.excel.EasyExcel;
import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.admin.dto.CreateOrderDTO;
import com.dr.driver.admin.dto.OrderExportDTO;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.dto.OrderPageParamDTO;
import com.dr.driver.admin.dto.ReviewOrderDTO;
import com.dr.driver.common.common.dto.response.AdminOrderResponse;
import com.dr.driver.common.common.util.PageUtil;
import com.dr.driver.service.entity.DriverVehicleOrder;
import com.dr.driver.service.service.OrderService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/order")
@Tag(name = "后台管理-订单管理")
@RequiredArgsConstructor
public class OrderManageController {

    private final OrderService orderService;

    @PostMapping("/list")
    @Operation(summary = "查询订单列表")
    @TokenRequired
    @RequirePermission("business:order:list")
    public ApiResult<IPage<AdminOrderResponse>> list(@Validated @RequestBody OrderPageParamDTO pageDTO) {
        Page<DriverVehicleOrder> pageObject = PageUtil.createPage(pageDTO.getPage(), pageDTO.getPageSize());
        IPage<AdminOrderResponse> pageResult = orderService.getAdminOrderPageList(pageObject, pageDTO);
        return ApiResult.success(pageResult);
    }

    @GetMapping("/detail")
    @Operation(summary = "查询订单详情")
    @TokenRequired
    @RequirePermission("business:order:list")
    public ApiResult<DriverVehicleOrder> detail(@RequestParam Long id) {
        DriverVehicleOrder order = orderService.getById(id);
        if (order == null) {
            return ApiResult.fail(400, "订单不存在");
        }
        return ApiResult.success(order);
    }

    @PostMapping("/export")
    @Operation(summary = "导出司机打卡订单列表")
    @TokenRequired
    @RequirePermission("business:order:list")
    public void export(@Validated @RequestBody OrderPageParamDTO pageDTO, HttpServletResponse response) throws IOException {
        List<Map<String, Object>> list = orderService.getOrderListForExport(pageDTO);

        // 转换为DTO列表
        List<OrderExportDTO> exportList = new ArrayList<>();
        for (Map<String, Object> map : list) {
            OrderExportDTO dto = new OrderExportDTO();
            dto.setActualPickupTime(getString(map, "actualPickupTime"));
            dto.setActualReturnTime(getString(map, "actualReturnTime"));
            dto.setDriverUsername(getString(map, "driverUsername"));
            dto.setDriverPhone(getString(map, "driverPhone"));
            dto.setLicensePlate(getString(map, "licensePlate"));
            dto.setDrivingMileage(getBigDecimal(map, "drivingMileage"));
            dto.setOrderStatus(getOrderStatus(map, "orderStatus"));
            dto.setPosMoneyTotal(getBigDecimal(map, "posMoneyTotal"));
            dto.setPosCount(getInteger(map, "posCount"));
            dto.setPosCashAmount(getBigDecimal(map, "posCashAmount"));
            dto.setPosCashCount(getInteger(map, "posCashCount"));
            exportList.add(dto);
        }

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("司机打卡订单数据", "UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

        EasyExcel.write(response.getOutputStream(), OrderExportDTO.class)
                .sheet("订单数据")
                .doWrite(exportList);
    }

    private BigDecimal getBigDecimal(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        return new BigDecimal(value.toString());
    }

    private Integer getInteger(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return Integer.parseInt(value.toString());
    }

    private String getString(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return null;
        }
        String str = value.toString();
        // 处理时间格式中的T
        if (str.contains("T")) {
            str = str.replace("T", " ");
        }
        return str;
    }

    private String getOrderStatus(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return null;
        }
        Integer status = getInteger(map, key);
        if (status == null) {
            return null;
        }
        return status == 0 ? "运行中" : "已结单";
    }

    @PostMapping("/reviewOrder")
    @Operation(summary = "审批订单")
    @TokenRequired
    public ApiResult<Object> reviewOrder(@RequestBody ReviewOrderDTO dto) {
        java.util.Map<String, Object> result = orderService.reviewOrder(dto.getId(), dto.getOrderStatus(), dto.getRemarks());
        boolean success = (Boolean) result.getOrDefault("success", false);
        if (success) {
            return ApiResult.success(result);
        } else {
            String message = (String) result.getOrDefault("message", "订单审批失败");
            return ApiResult.fail(400, message);
        }
    }

    @PostMapping("/batchCreate")
    @Operation(summary = "批量创建订单")
    @TokenRequired
    public ApiResult<Object> batchCreateOrders(@RequestBody CreateOrderDTO dto) {
        try {
            // 转换为Map列表
            List<Map<String, Object>> orderList = new ArrayList<>();
            for (CreateOrderDTO.OrderItem item : dto.getOrders()) {
                Map<String, Object> orderMap = new HashMap<>();
                orderMap.put("driverId", item.getDriverId());
                orderMap.put("vehicleId", item.getVehicleId());
                orderMap.put("actualPickupTime", item.getActualPickupTime());
                orderMap.put("actualReturnTime", item.getActualReturnTime());
                orderMap.put("remarks", item.getRemarks());
                orderList.add(orderMap);
            }
            Map<String, Object> result = orderService.batchCreateOrders(orderList);
            return ApiResult.success(result);
        } catch (Exception e) {
            return ApiResult.fail(400, "批量创建订单失败: " + e.getMessage());
        }
    }

    @GetMapping("/vehicleList")
    @Operation(summary = "根据车牌号模糊查询车辆列表")
    @TokenRequired
    public ApiResult<List<Map<String, Object>>> listVehiclesByLicensePlate(@RequestParam String licensePlate) {
        List<Map<String, Object>> list = orderService.listVehiclesByLicensePlate(licensePlate);
        return ApiResult.success(list);
    }

}
