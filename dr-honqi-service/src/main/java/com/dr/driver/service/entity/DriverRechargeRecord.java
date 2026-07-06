package com.dr.driver.service.entity;

import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 司机充值记录表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "司机充值记录表")
public class DriverRechargeRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "支付通道编码，关联driver_pay_channel表的channel_code")
    @TableField("channel_code")
    private String channelCode;

    @Schema(description = "充值唯一流水号（业务单号），如RC202602020001")
    @TableField("recharge_no")
    private String rechargeNo;

    @Schema(description = "司机ID，关联司机表主键")
    @TableField("driver_id")
    private Long driverId;

    @Schema(description = "充值金额（元），正数，仅记录实际充值金额")
    @TableField("recharge_amount")
    private BigDecimal rechargeAmount;

    @Schema(description = "充值交易状态 0-待支付 1-充值成功 2-充值失败 3-已取消")
    @TableField("trade_status")
    private Integer tradeStatus;

    @Schema(description = "第三方支付平台交易单号（如微信/支付宝transaction_id），对账核心依据")
    @TableField("third_trade_no")
    private String thirdTradeNo;

    @Schema(description = "第三方交易完成时间（成功/失败均记录）")
    @TableField("trade_complete_time")
    private LocalDateTime tradeCompleteTime;

    @Schema(description = "操作人（司机本人/后台管理员）")
    @TableField("operator")
    private String operator;

    @Schema(description = "充值发起时间（记录创建时间）")
    @TableField("create_time")
    private LocalDateTime createTime;

    @Schema(description = "记录更新时间（状态变更时间）")
    @TableField("update_time")
    private LocalDateTime updateTime;


}
