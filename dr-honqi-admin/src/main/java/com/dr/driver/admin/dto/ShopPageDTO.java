package com.dr.driver.admin.dto;

import com.dr.driver.common.common.dto.PageLimit;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 车行管理分页DTO
 */
@Data
public class ShopPageDTO extends PageLimit {

    @Schema(description = "车行名称")
    private String shopName;

    @Schema(description = "车行编号")
    private String shopCode;

    @Schema(description = "车行状态：0-禁用，1-启用")
    private Integer status;

    @Schema(description = "联系人")
    private String contactPerson;

    @Schema(description = "联系电话")
    private String contactPhone;

} 