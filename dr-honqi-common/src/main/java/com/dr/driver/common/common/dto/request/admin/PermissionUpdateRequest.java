package com.dr.driver.common.common.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
@Schema(description = "更新权限请求")
public class PermissionUpdateRequest {

    @NotNull(message = "权限ID不能为空")
    @Schema(description = "权限ID")
    private Long id;

    @Schema(description = "权限名称")
    private String permName;

    @Schema(description = "权限编码")
    private String permCode;

    @Schema(description = "权限类型（0=菜单权限，1=按钮权限，2=接口权限）")
    private Integer permType;

    @Schema(description = "父权限ID（0=顶级权限）")
    private Long parentId;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "状态：0=禁用，1=正常")
    private Integer status;
}

