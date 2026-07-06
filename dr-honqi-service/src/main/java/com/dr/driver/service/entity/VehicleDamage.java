package com.dr.driver.service.entity;

import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 车辆破损记录表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "车辆破损记录表")
public class VehicleDamage implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "破损ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "车辆ID")
    private Long vehicleId;

    @Schema(description = "关联订单")
    private Long orderId;

    @Schema(description = "上报车行ID")
    private Long shopId;

    @Schema(description = "破损发生时间")
    private LocalDateTime damageTime;

    @Schema(description = "破损类型")
    private String damageType;

    @Schema(description = "严重程度：0=轻微，1=中度，2=严重")
    private Integer damageLevel;

    @Schema(description = "责任方：0=司机，1=车行，2=车主")
    private Integer responsibleParty;

    @Schema(description = "维修费用（元）")
    private BigDecimal repairCost;

    @Schema(description = "维修状态：0=未维修，1=已维修")
    private Integer repairStatus;

    @Schema(description = "破损照片URL")
    private String damagePhotoUrl;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;


}
