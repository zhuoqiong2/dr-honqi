package com.dr.driver.service.entity;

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
 * 司机-车行租车协议表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "司机-车行租车协议表")
public class DriverShopAgreement implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "协议ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "关联订单ID（FK→rental_order）")
    private Long orderId;

    @Schema(description = "司机ID（FK→driver）")
    private Long driverId;

    @Schema(description = "车行ID（FK→vehicle_shop）")
    private Long shopId;

    @Schema(description = "车辆ID（FK→vehicle）")
    private Long vehicleId;

    @Schema(description = "协议编号")
    private String agreementNo;

    @Schema(description = "条款版本")
    private String termsVersion;

    @Schema(description = "责任条款")
    private String liabilityTerms;

    @Schema(description = "保险范围")
    private String insuranceCoverage;

    @Schema(description = "司机确认时间")
    private LocalDateTime confirmTime;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;


}
