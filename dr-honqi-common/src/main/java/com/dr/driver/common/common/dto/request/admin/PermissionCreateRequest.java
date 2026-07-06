package com.dr.driver.common.common.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
@Schema(description = "创建权限请求")
public class PermissionCreateRequest {

    @NotBlank(message = "权限名称不能为空")
    @Schema(description = "权限名称")
    private String permName;

    @NotBlank(message = "权限编码不能为空")
    @Schema(description = "权限编码")
    private String permCode;

    @NotNull(message = "权限类型不能为空")
    @Schema(description = "权限类型（0=菜单权限，1=按钮权限，2=接口权限）")
    private Integer permType;

    @NotNull(message = "父权限ID不能为空")
    @Schema(description = "父权限ID（0=顶级权限）")
    private Long parentId;

    @NotNull(message = "排序不能为空")
    @Schema(description = "排序")
    private Integer sort;

    @NotNull(message = "状态不能为")
    @Schema(description = "状态：0=禁用，1=正常")
    private Integer status;
}

