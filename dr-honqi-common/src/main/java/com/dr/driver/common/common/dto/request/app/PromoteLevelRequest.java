package com.dr.driver.common.common.dto.request.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 晋升等级请求
 */
@Data
@Schema(description = "晋升等级请求")
public class PromoteLevelRequest {

    @NotNull(message = "目标等级不能为空")
    @Schema(description = "目标等级(1-5)", example = "2")
    private Integer targetLevel;


    @Schema(description = "类型= 0-晋升，1-降级")
    private Integer targetType;

}