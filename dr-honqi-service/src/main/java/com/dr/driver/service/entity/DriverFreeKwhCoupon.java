package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.DecimalMax;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 司机免费换电优惠券表
 */
@Data
@TableName("driver_free_kwh_coupon")
@Schema(name = "DriverFreeKwhCoupon", description = "司机免费换电优惠券表")
public class DriverFreeKwhCoupon {

    /**
     * 主键ID（雪花ID）
     */
    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键ID（雪花ID）")
    private Long id;

    /**
     * ChargingHub优惠券ID
     */
    @Schema(description = "ChargingHub优惠券ID")
    private String couponId;

    /**
     * 司机ID
     */
    @Schema(description = "司机ID")
    private Long driverId;

    /**
     * 赠送的电量度数
     */
    @Schema(description = "赠送的电量度数")
    private BigDecimal kwhAmount;

    /**
     * 优惠券过期时间
     */
    @Schema(description = "优惠券过期时间")
    private LocalDateTime expireTime;

    /**
     * 状态: 0-未使用, 1-已使用, 2-已过期
     */
    @Schema(description = "状态: 0-未使用, 1-已使用, 2-已过期")
    private Integer status;

    /**
     * 送电优惠券日期 (yyyy-MM-dd)
     */
    @Schema(description = "送电优惠券日期 (yyyy-MM-dd)")
    private String couponDate;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    /**
     * 修改时间
     */
    @Schema(description = "修改时间")
    private LocalDateTime updateTime;

}
