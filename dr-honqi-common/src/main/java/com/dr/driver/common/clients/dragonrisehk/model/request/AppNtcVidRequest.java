package com.dr.driver.common.clients.dragonrisehk.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * NFC VID查询请求
 */
@Data
@Schema(description = "NFC VID查询请求")
public class AppNtcVidRequest {

    @Schema(description = "哈希值(64位十六进制字符串)", required = true)
    private String nfcNo;
}