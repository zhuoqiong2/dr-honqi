package com.dr.driver.common.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.List;

/**
 * 订单分页查询请求DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "订单分页查询请求DTO")
public class OrderPageParamDTO extends PageLimit {

    @Schema(description = "司机用户名（模糊查询）")
    private String driverUsername;

    @Schema(description = "车牌号（模糊查询）")
    private String licensePlate;

    @Schema(description = "实际取车时间-开始（格式：yyyy-MM-dd HH:mm:ss）")
    private String actualPickupTimeStart;

    @Schema(description = "实际取车时间-结束（格式：yyyy-MM-dd HH:mm:ss）")
    private String actualPickupTimeEnd;

    @Schema(description = "实际还车时间-开始（格式：yyyy-MM-dd HH:mm:ss）")
    private String actualReturnTimeStart;

    @Schema(description = "实际还车时间-结束（格式：yyyy-MM-dd HH:mm:ss）")
    private String actualReturnTimeEnd;

    @Schema(description = "行驶里程（公里）-最小值")
    private BigDecimal drivingMileageStart;

    @Schema(description = "行驶里程（公里）-最大值")
    private BigDecimal drivingMileageEnd;

    @Schema(description = "POS笔数")
    private Integer posCount;

    @Schema(description = "POS现金金额-最小值")
    private BigDecimal posCashAmountStart;

    @Schema(description = "POS现金金额-最大值")
    private BigDecimal posCashAmountEnd;

    @Schema(description = "POS现金笔数")
    private Integer posCashCount;

    @Schema(description = "POS总金额-最小值")
    private BigDecimal posMoneyTotalStart;

    @Schema(description = "POS总金额-最大值")
    private BigDecimal posMoneyTotalEnd;

    @Schema(description = "排除的用户名列表")
    private List<String> excludeUsernames;
}