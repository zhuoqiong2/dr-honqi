package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import javax.validation.constraints.NotNull;

/**
 * 订单审批DTO
 */
@Data
public class ReviewOrderDTO {
    
    /**
     * 订单ID
     */
    @NotNull(message = "订单ID不能为空")
    private Long id;

    @Schema(description = "状态：1=审批通过， 2=审批拒绝")
    @NotNull(message = "订单状态不能为空")
    private Integer orderStatus;

    @Schema(description = "备注")
    private String remarks;
}