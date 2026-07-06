package com.dr.driver.admin.controller;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.admin.dto.DriverVehicleOrderExportRequestDTO;
import com.dr.driver.admin.dto.DriverVehicleOrderImportListener;
import com.dr.driver.admin.dto.DriverVehicleOrderTemplate;
import com.dr.driver.admin.dto.VehicleChargeExportRequestDTO;
import com.dr.driver.admin.dto.VehicleChargeImportListener;
import com.dr.driver.admin.dto.VehicleChargeImportRequestDTO;
import com.dr.driver.admin.dto.VehicleChargeListDTO;
import com.dr.driver.admin.dto.VehicleChargeTemplate;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.dto.VehicleChargePageParamDTO;
import com.dr.driver.service.entity.DriverVehicleOrder;
import com.dr.driver.service.entity.VehicleCharge;
import com.dr.driver.service.mapper.DriverVehicleOrderMapper;
import com.dr.driver.service.mapper.VehicleChargeMapper;
import com.dr.driver.service.service.DriverUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/dataManage")
@Tag(name = "数据管理")
@RequiredArgsConstructor
public class AdminDataManageController {

    private final DriverVehicleOrderMapper driverVehicleOrderMapper;
    private final VehicleChargeMapper vehicleChargeMapper;
    private final DriverUserService driverUserService;

    @PostMapping("/vehicleCharge/export")
    @Operation(summary = "导出车辆充电记录")
    public void exportVehicleCharge(
            @Parameter(description = "导出请求参数") @RequestBody VehicleChargeExportRequestDTO request,
            HttpServletResponse response) throws IOException {

        List<VehicleCharge> list = vehicleChargeMapper.selectListByConditions(
                request.getDriverId(),
                request.getType(),
                request.getStartTime(),
                request.getEndTime());

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("车辆充电记录", "UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

        EasyExcel.write(response.getOutputStream(), VehicleCharge.class)
                .sheet("车辆充电记录")
                .doWrite(list);
    }

    @GetMapping("/vehicleCharge/template")
    @Operation(summary = "下载车辆充电记录导入模板")
    public void downloadVehicleChargeTemplate(HttpServletResponse response) throws IOException {

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("车辆充电记录导入模板", "UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

        // 创建示例数据
        List<VehicleChargeTemplate> sampleList = new ArrayList<>();
        VehicleChargeTemplate sample = new VehicleChargeTemplate();
        sample.setPhone("13800138000");
        sample.setUserId(1L);
        sample.setOrderId("123");
        sample.setOrderTime("2026-04-01 10:00:00");
        sample.setChargeAmount(new java.math.BigDecimal("50.00"));
        sample.setChargeFee(new java.math.BigDecimal("100.00"));
        sampleList.add(sample);

        EasyExcel.write(response.getOutputStream(), VehicleChargeTemplate.class)
                .sheet("导入模板")
                .doWrite(sampleList);
    }

    @PostMapping("/vehicleCharge/import")
    @Operation(summary = "导入车辆充电记录")
    public ApiResult<String> importVehicleCharge(@Validated VehicleChargeImportRequestDTO request) throws IOException {
        // 使用监听器方式读取
        VehicleChargeImportListener listener = new VehicleChargeImportListener(driverUserService, vehicleChargeMapper, request.getType());
        EasyExcel.read(request.getFile().getInputStream(), VehicleChargeTemplate.class, listener).sheet().doRead();

        // 返回结果，包含失败的用户名
        String message = "导入完成，成功 " + listener.getSuccessCount() + " 条，失败 " + listener.getFailCount() + " 条";
        if (!listener.getFailedUsernames().isEmpty()) {
            message += "。失败用户名: " + String.join(", ", listener.getFailedUsernames());
        }
        return ApiResult.success(message);
    }

    @PostMapping("/vehicleCharge/list")
    @Operation(summary = "查询换电列表")
    @TokenRequired
    @RequirePermission("business:vehicleCharge:list")
    public ApiResult<IPage<VehicleChargeListDTO>> list(@Valid @RequestBody VehicleChargePageParamDTO paramDTO) {
        // 构建查询参数
        VehicleChargePageParamDTO param = new VehicleChargePageParamDTO();
        param.setDriverId(paramDTO.getDriverId());
        param.setType(paramDTO.getType());
        param.setPhone(paramDTO.getPhone());
        param.setPlateNumber(paramDTO.getPlateNumber());
        param.setChargeDateStart(paramDTO.getChargeDateStart());
        param.setChargeDateEnd(paramDTO.getChargeDateEnd());
        param.setRwbSettleStatus(paramDTO.getRwbSettleStatus());
        param.setPage(paramDTO.getPage());
        param.setPageSize(paramDTO.getPageSize());

        // 分页查询
        int offset = (int) ((param.getPage() - 1) * param.getPageSize());
        int limit = param.getPageSize();

        List<Map<String, Object>> list = vehicleChargeMapper.selectPageList(param, offset, limit);
        long total = vehicleChargeMapper.selectCount(param);

        // 转换为DTO列表
        List<VehicleChargeListDTO> dtoList = new ArrayList<>();
        for (Map<String, Object> map : list) {
            dtoList.add(VehicleChargeListDTO.fromMap(map));
        }

        Page<VehicleChargeListDTO> page = new Page<>(param.getPage(), param.getPageSize(), total);
        page.setRecords(dtoList);

        return ApiResult.success(page);
    }

    @PostMapping("/driverVehicleOrder/export")
    @Operation(summary = "导出司机租车订单")
    public void exportDriverVehicleOrder(
            @Parameter(description = "导出请求参数") @RequestBody DriverVehicleOrderExportRequestDTO request,
            HttpServletResponse response) throws IOException {

        List<DriverVehicleOrder> list = driverVehicleOrderMapper.selectListByConditions(
                request.getDriverId(),
                request.getOrderStatus(),
                request.getStartTime(),
                request.getEndTime(),
                request.getExcludeUsernames());

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("司机租车订单", "UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

        EasyExcel.write(response.getOutputStream(), DriverVehicleOrder.class)
                .sheet("司机租车订单")
                .doWrite(list);
    }

    @GetMapping("/driverVehicleOrder/template")
    @Operation(summary = "下载司机租车订单导入模板")
    public void downloadDriverVehicleOrderTemplate(HttpServletResponse response) throws IOException {

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("司机租车订单导入模板", "UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

        // 创建示例数据
        List<DriverVehicleOrderTemplate> sampleList = new ArrayList<>();
        DriverVehicleOrderTemplate sample = new DriverVehicleOrderTemplate();
        sample.setUsername("testuser");
        sample.setActualPickupTime("2026-04-01T09:00:00");
        sample.setActualReturnTime("2026-04-01T21:00:00");
        sample.setDrivingMileage(new java.math.BigDecimal("200.00"));
        sample.setPosMoneyTotal(new java.math.BigDecimal("500.00"));
        sample.setPosCount(10);
        sample.setPosCashAmount(new java.math.BigDecimal("100.00"));
        sample.setPosCashCount(2);
        sampleList.add(sample);

        EasyExcel.write(response.getOutputStream(), DriverVehicleOrderTemplate.class)
                .sheet("导入模板")
                .doWrite(sampleList);
    }

    @PostMapping("/driverVehicleOrder/import")
    @Operation(summary = "导入司机租车订单")
    public ApiResult<String> importDriverVehicleOrder(@Parameter(description = "Excel文件") @RequestParam MultipartFile file) throws IOException {
        // 使用监听器方式读取
        DriverVehicleOrderImportListener listener = new DriverVehicleOrderImportListener(driverUserService, driverVehicleOrderMapper);
        EasyExcel.read(file.getInputStream(), DriverVehicleOrderTemplate.class, listener).sheet().doRead();

        // 返回结果，包含失败的用户名
        String message = "导入完成，成功 " + listener.getSuccessCount() + " 条，失败 " + listener.getFailCount() + " 条";
        if (!listener.getFailedUsernames().isEmpty()) {
            message += "。失败用户名: " + String.join(", ", listener.getFailedUsernames());
        }
        return ApiResult.success(message);
    }
}