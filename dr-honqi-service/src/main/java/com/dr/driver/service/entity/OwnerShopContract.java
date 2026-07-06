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
 * 车主-车行托管协议表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "车主-车行托管协议表")
public class OwnerShopContract implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "协议ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "车主ID（FK→vehicle_owner）")
    private Long ownerId;

    @Schema(description = "车行ID（FK→vehicle_shop）")
    private Long shopId;

    @Schema(description = "托管车辆ID（FK→vehicle）")
    private Long vehicleId;

    @Schema(description = "协议编号")
    private String contractNo;

    @Schema(description = "生效时间")
    private LocalDateTime startDate;

    @Schema(description = "到期时间")
    private LocalDateTime endDate;

    @Schema(description = "车行佣金比例（%）")
    private BigDecimal commissionRate;

    @Schema(description = "维修责任约定")
    private String maintenanceResponsibility;

    @Schema(description = "状态：0=失效，1=生效，2=已解除")
    private Integer contractStatus;

    @Schema(description = "签署时间")
    private LocalDateTime signTime;

    @Schema(description = "终止原因")
    private String terminateReason;

    @Schema(description = "终止时间")
    private LocalDateTime terminateTime;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;


}
