package com.dr.driver.common.common.dto.response.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * NFC打卡记录响应
 */
@Data
@Schema(description = "NFC打卡记录")
public class NfcRecordResponse {

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "哈希值")
    private String hash;

    @Schema(description = "VID")
    private String vid;

    @Schema(description = "NFC编号")
    private String nfcNo;

    @Schema(description = "是否有效 0-无效 1-有效")
    private Integer valid;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "打卡类型 0-上班 1-下班")
    private Integer clockType;
}