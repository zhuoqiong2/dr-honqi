package com.dr.driver.service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 充值响应DTO
 */
@Data
public class RechargeResponseDTO {

    @Schema(description = "响应消息")
    private String message;

    @Schema(description = "支付跳转URL")
    private String payUrl;

}
