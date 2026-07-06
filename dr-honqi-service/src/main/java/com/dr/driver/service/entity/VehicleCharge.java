package com.dr.driver.service.entity;

import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 车辆充电记录表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("vehicle_charge")
@Schema(description = "车辆充电记录表")
public class VehicleCharge implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 类型：1-充电 2-换电
     */
    @Schema(description = "类型：1-充电 2-换电")
    private Integer type;

    @Schema(description = "订单ID")
    private String orderId;

    @Schema(description = "城市名")
    private String cityName;

    @Schema(description = "运营公司名称")
    private String opCompanyName;

    @Schema(description = "关联ID（如CouponID）")
    private String referenceId;

    @Schema(description = "充电记录ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "车牌号")
    private String plateNumber;

    @Schema(description = "充电站ID")
    private Long stationId;

    @Schema(description = "充电站名称")
    private String stationName;

    @Schema(description = "订单时间")
    private String orderTime;

    @Schema(description = "充电度数（度）")
    private BigDecimal chargeAmount;

    @Schema(description = "充电费用（元）")
    private BigDecimal chargeFee;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;

    /**
     * RWB结算状态：0-未计算RWB 1-已计算RWB 2-未匹配到driver_id
     */
    @Schema(description = "RWB结算状态：0-未计算RWB 1-已计算RWB 2-未匹配到driver_id")
    private Integer rwbSettleStatus;

    /**
     * 换电日期（yyyy-MM-dd格式）
     */
    @Schema(description = "换电日期")
    private String chargeDate;


}