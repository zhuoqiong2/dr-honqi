package com.dr.driver.service.dto;

import lombok.Data;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

/**
 * 钱包账单明细查询请求DTO
 */
@Data
public class WalletBillDetailRequestDTO {

    /**
     * 页码
     */
    @NotNull(message = "页码不能为空")
    @Min(value = 1, message = "页码必须大于0")
    private Integer page;

    /**
     * 每页大小
     */
    @NotNull(message = "每页大小不能为空")
    @Min(value = 1, message = "每页大小必须大于0")
    private Integer pageSize;

    /**
     * 交易类型：0=充值，1=提现，2=租车，3=充电，4=换电，5=其他
     */
    private Integer transactionType;

    /**
     * 交易状态：0=处理中，1=成功，2=失败
     */
    private Integer transactionStatus;

}
