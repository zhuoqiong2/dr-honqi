package com.dr.driver.admin.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单导出DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "订单导出DTO")
public class OrderExportDTO {

    @ExcelProperty("上班时间")
    @Schema(description = "上班时间")
    private String actualPickupTime;

    @ExcelProperty("下班时间")
    @Schema(description = "下班时间")
    private String actualReturnTime;

    @ExcelProperty("司机用户名")
    @Schema(description = "司机用户名")
    private String driverUsername;

    @ExcelProperty("司机手机号")
    @Schema(description = "司机手机号")
    private String driverPhone;

    @ExcelProperty("车牌号")
    @Schema(description = "车牌号")
    private String licensePlate;

    @ExcelProperty("行驶里程(km)")
    @Schema(description = "行驶里程(km)")
    private BigDecimal drivingMileage;

    @ExcelProperty("订单状态")
    @Schema(description = "订单状态：运行中/已结单")
    private String orderStatus;

    @ExcelProperty("POS总金额")
    @Schema(description = "POS总金额")
    private BigDecimal posMoneyTotal;

    @ExcelProperty("POS笔数")
    @Schema(description = "POS笔数")
    private Integer posCount;

    @ExcelProperty("现金金额")
    @Schema(description = "现金金额")
    private BigDecimal posCashAmount;

    @ExcelProperty("现金笔数")
    @Schema(description = "现金笔数")
    private Integer posCashCount;
}