package com.dr.driver.common.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 车辆充电/换电分页查询请求DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "车辆充电/换电分页查询请求DTO")
public class VehicleChargePageParamDTO extends PageLimit {

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "类型（1=充电 2=换电）")
    private Integer type;

    @Schema(description = "手机号（模糊查询）")
    private String phone;

    @Schema(description = "车牌号（模糊查询）")
    private String plateNumber;

    @Schema(description = "充电日期-开始（格式：yyyy-MM-dd）")
    private String chargeDateStart;

    @Schema(description = "充电日期-结束（格式：yyyy-MM-dd）")
    private String chargeDateEnd;

    @Schema(description = "RWB结算状态（0=待结算 1=已结算 2=未匹配到司机）")
    private Integer rwbSettleStatus;
}