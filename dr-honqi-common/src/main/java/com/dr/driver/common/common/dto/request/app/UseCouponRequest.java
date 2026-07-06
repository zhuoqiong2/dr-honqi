package com.dr.driver.common.common.dto.request.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
@Schema(description = "使用优惠券换电请求")
public class UseCouponRequest {

    @NotNull(message = "优惠券ID不能为空")
    @Schema(description = "优惠券ID")
    private Long couponId;

}
