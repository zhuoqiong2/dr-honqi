package com.dr.driver.common.common.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
@Schema(description = "创建菜单请求")
public class MenuCreateRequest {

    @NotBlank(message = "菜单名称不能为空")
    @Schema(description = "菜单名称")
    private String menuName;

    @Schema(description = "菜单路由路径")
    private String menuPath;

    @Schema(description = "菜单图标")
    private String menuIcon;

    @NotNull(message = "父菜单ID不能为空")
    @Schema(description = "父菜单ID（0=顶级菜单）")
    private Long parentId;

    @Schema(description = "关联权限ID")
    private Long permId;

    @NotNull(message = "排序不能为空")
    @Schema(description = "排序")
    private Integer sort;

    @NotNull(message = "是否显示不能为空")
    @Schema(description = "是否显示（0=隐藏，1=显示）")
    private Integer isShow;
}

