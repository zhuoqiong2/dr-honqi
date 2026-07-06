package com.dr.driver.common.common.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "菜单查询请求")
public class MenuQueryRequest {

    @Schema(description = "菜单名称（模糊查询）")
    private String menuName;

    @Schema(description = "父菜单ID")
    private Long parentId;

    @Schema(description = "是否显示（0=隐藏，1=显示）")
    private Integer isShow;
}

