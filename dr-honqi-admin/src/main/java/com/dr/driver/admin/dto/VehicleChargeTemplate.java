package com.dr.driver.admin.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 车辆充电记录导入模板
 */
@Data
public class VehicleChargeTemplate {

    @ExcelProperty("用户id")
    private Long userId;

    @ExcelProperty("手机号")
    private String phone;

    @ExcelProperty("order_id")
    private String orderId;

    @ExcelProperty("city_name")
    private String cityName;

    @ExcelProperty("station_id")
    private Long stationId;

    @ExcelProperty("station_name")
    private String stationName;

    @ExcelProperty("order_time")
    private String orderTime;

    @ExcelProperty("换电电量")
    private BigDecimal chargeAmount;

    @ExcelProperty("订单总金额（原价）")
    private BigDecimal chargeFee;

    @ExcelProperty("plate_number")
    private String plateNumber;

    @ExcelProperty("op_company_name")
    private String opCompanyName;

    @ExcelProperty("dt")
    private String dt;
}