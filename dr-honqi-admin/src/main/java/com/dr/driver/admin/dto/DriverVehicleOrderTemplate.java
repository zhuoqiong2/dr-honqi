package com.dr.driver.admin.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 司机租车订单导入模板
 */
@Data
public class DriverVehicleOrderTemplate {

    @ExcelProperty("用户名")
    private String username;

    @ExcelProperty("实际取车时间")
    private String actualPickupTime;

    @ExcelProperty("实际还车时间")
    private String actualReturnTime;

    @ExcelProperty("行驶里程")
    private BigDecimal drivingMileage;

    @ExcelProperty("POS总金额")
    private BigDecimal posMoneyTotal;

    @ExcelProperty("POS次数")
    private Integer posCount;

    @ExcelProperty("现金金额")
    private BigDecimal posCashAmount;

    @ExcelProperty("现金次数")
    private Integer posCashCount;
}