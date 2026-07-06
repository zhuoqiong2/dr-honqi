package com.dr.driver.common.common.dto.request.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
@Schema(description = "还车请求DTO")
public class AppReturnVehicleRequestDTO {

    @Schema(description = "订单号")
    @NotBlank(message = "订单号不能为空")
    private String orderNo;

    @Schema(description = "车辆ID")
    @NotNull(message = "车辆ID不能为空")
    private Long vehicleId;

    @Schema(description = "还车车行ID")
    @NotNull(message = "还车车行ID不能为空")
    private Long returnShopId;

}
