package com.dr.driver.service.entity;

import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Date;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 资金流水记录表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "资金流水记录表")
public class DriverWalletTransactionLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "流水ID（PK）")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "司机id")
    @TableField("driver_id")
    private Long driverId;

    @Schema(description = "交易金额（+收入，-支出）")
    @TableField("amount")
    private BigDecimal amount;

    @Schema(description = "交易前的总金额")
    @TableField("front_amount")
    private BigDecimal frontAmount;

    @Schema(description = "交易后的总金额")
    @TableField("after_amount")
    private BigDecimal afterAmount;

    @Schema(description = "类型：0=充值，1=提现，2=租车，3=充电，4=换电，5-其他")
    @TableField("transaction_type")
    private Integer transactionType;

    @Schema(description = "状态：0=处理中，1=成功，2=失败")
    @TableField("transaction_status")
    private Integer transactionStatus;

    @Schema(description = "充值单号")
    @TableField("recharge_no")
    private String rechargeNo;

    @Schema(description = "备注")
    @TableField("remark")
    private String remark;

    @Schema(description = "创建时间")
    @TableField("create_time")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    @TableField("update_time")
    private LocalDateTime updateTime;


}
