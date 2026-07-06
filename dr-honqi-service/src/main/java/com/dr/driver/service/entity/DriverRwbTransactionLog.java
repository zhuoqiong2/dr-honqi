package com.dr.driver.service.entity;

import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * RWB变动流水表
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "RWB变动流水表")
public class DriverRwbTransactionLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "流水ID（PK）")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "司机id")
    @TableField("driver_id")
    private Long driverId;

    @Schema(description = "变动RWB数量（+收入，-支出）")
    @TableField("rwb_amount")
    private BigDecimal rwbAmount;

    @Schema(description = "变动前RWB余额")
    @TableField("front_rwb_balance")
    private BigDecimal frontRwbBalance;

    @Schema(description = "变动后RWB余额")
    @TableField("after_rwb_balance")
    private BigDecimal afterRwbBalance;

    @Schema(description = "类型：0=日产出，1=兑换优惠券，2=购买免租，3=其他")
    @TableField("transaction_type")
    private Integer transactionType;

    @Schema(description = "变动日期（YYYY-MM-DD）")
    @TableField("transaction_date")
    private String transactionDate;

    @Schema(description = "备注")
    @TableField("remark")
    private String remark;

    @Schema(description = "创建时间")
    @TableField("create_time")
    private LocalDateTime createTime;

    @Schema(description = "司机用户名（关联查询）")
    @TableField(exist = false)
    private String driverName;
}