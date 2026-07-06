package com.dr.driver.admin.dto;

import com.dr.driver.common.common.dto.PageLimit;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 资金流水记录分页DTO
 */
@Data
public class WalletTransactionLogPageDTO extends PageLimit {

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "交易类型：0=充值，1=提现，2=租车，3=充电，4=换电，5-其他")
    private Integer transactionType;

    @Schema(description = "交易状态：0=处理中，1=成功，2=失败")
    private Integer transactionStatus;

    @Schema(description = "充值单号")
    private String rechargeNo;

    @Schema(description = "备注")
    private String remark;

}
