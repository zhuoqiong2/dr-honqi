package com.dr.driver.common.common.dto.request.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import java.math.BigDecimal;

/**
 * RWB兑换请求
 */
@Data
@Schema(description = "RWB兑换请求")
public class ExchangeRwbRequest {

    @NotNull(message = "rwbAmount不能为空")
    @Positive(message = "rwbAmount必须为正数")
    @Schema(description = "要兑换的RWB数量", required = true, example = "10")
    private BigDecimal rwbAmount;

}
