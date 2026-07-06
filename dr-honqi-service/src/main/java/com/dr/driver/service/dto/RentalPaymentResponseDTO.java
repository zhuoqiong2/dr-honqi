package com.dr.driver.service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 租车付款响应DTO
 */
@Data
public class RentalPaymentResponseDTO {

    @Schema(description = "响应消息")
    private String message;

}
