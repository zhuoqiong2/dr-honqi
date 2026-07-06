package com.dr.driver.common.common.dto.request.app;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import lombok.Data;

/**
 * NFC打卡记录查询请求
 */
@Data
@Schema(description = "NFC打卡记录查询请求")
public class AppNfcRecordPageRequest {

    @Schema(description = "页码，默认1", example = "1")
    @Min(value = 1, message = "页码不能小于1")
    private Integer page = 1;

    @Schema(description = "每页数量，默认10", example = "10")
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能大于100")
    private Integer size = 10;
}