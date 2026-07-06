package com.dr.driver.service.entity.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 菜单按钮实体类
 * 用于存储每个菜单的操作按钮信息，如列表、新增、编辑、删除等
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "菜单按钮实体类")
public class MenuButton implements Serializable {

    private static final long serialVersionUID=1L;

    @Schema(description = "按钮ID")
    private Long buttonId;

    @Schema(description = "按钮名称")
    private String buttonName;

    @Schema(description = "按钮类型")
    private String buttonType;

    @Schema(description = "按钮图标")
    private String buttonIcon;

    @Schema(description = "按钮权限码")
    private String buttonPerm;

    @Schema(description = "按钮排序")
    private Integer sort;

    @Schema(description = "按钮状态")
    private Integer status;
}
