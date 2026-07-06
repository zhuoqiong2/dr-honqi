package com.dr.driver.common.clients.dragonrisehk.model.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * NFC VID查询响应
 */
@Data
@Schema(description = "NFC VID查询响应")
public class AppNtcVidResponse {

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "哈希值")
    private String hash;

    @Schema(description = "VID")
    private String vid;

    @Schema(description = "NFC编号")
    private String nfcNo;

    @Schema(description = "是否有效")
    private Integer valid;

    @Schema(description = "日期")
    private String date;

    @Schema(description = "创建时间")
    private String createdAt;

    @Schema(description = "items列表（第三方返回格式）")
    private List<AppNtcVidResponse> items;
}