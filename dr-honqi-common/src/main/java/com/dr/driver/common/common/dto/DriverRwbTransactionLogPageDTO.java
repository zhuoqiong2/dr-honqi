package com.dr.driver.common.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * RWB账变记录分页DTO
 */
@Data
public class DriverRwbTransactionLogPageDTO extends PageLimit {

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "用户名（模糊查询）")
    private String username;

    @Schema(description = "变动类型：0=日产出，1=兑换优惠券，2=购买免租，3=成就奖励，5=里程挖矿产出，6=POS挖矿产出，7=换电奖励产出，99=其他")
    private Integer transactionType;

    @Schema(description = "变动日期（开始）")
    private String transactionDateStart;

    @Schema(description = "变动日期（结束）")
    private String transactionDateEnd;
}