package com.dr.driver.common.common.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "权限查询请求")
public class PermissionQueryRequest {

    @Schema(description = "权限名称（模糊查询）")
    private String permName;

    @Schema(description = "权限编码（模糊查询）")
    private String permCode;

    @Schema(description = "权限类型（0=菜单权限，1=按钮权限，2=接口权限）")
    private Integer permType;

    @Schema(description = "父权限ID（0=顶级权限）")
    private Long parentId;

    @Schema(description = "状态：0=禁用，1=正常")
    private Integer status;
}

