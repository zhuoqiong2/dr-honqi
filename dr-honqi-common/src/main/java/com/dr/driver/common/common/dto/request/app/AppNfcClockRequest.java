package com.dr.driver.common.common.dto.request.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * NFC打卡请求
 */
@Data
@Schema(description = "NFC打卡请求")
public class AppNfcClockRequest {

    @Schema(description = "哈希值", required = true)
    private String nfcNo;

    @Schema(description = "打卡类型 0-上班 1-下班", required = true)
    private Integer clockType;
}