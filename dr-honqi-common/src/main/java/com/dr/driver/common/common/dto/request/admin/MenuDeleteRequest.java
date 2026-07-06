package com.dr.driver.common.common.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "删除菜单请求")
public class MenuDeleteRequest {

    @Schema(description = "菜单ID")
    private Long menuId;
}

