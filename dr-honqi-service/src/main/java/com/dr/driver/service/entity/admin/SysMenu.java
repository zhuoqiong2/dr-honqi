package com.dr.driver.service.entity.admin;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.io.Serializable;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "系统菜单表")
public class SysMenu implements Serializable {

    private static final long serialVersionUID=1L;

      @Schema(description = "菜单ID")
      @TableId(value = "menu_id", type = IdType.AUTO)
      private Long menuId;

      @Schema(description = "菜单名称")
      private String menuName;

      @Schema(description = "菜单路径")
      private String menuPath;

      @Schema(description = "菜单图标")
      private String menuIcon;

      @Schema(description = "父菜单ID")
      private Long parentId;

      @Schema(description = "权限ID")
      private Long permId;

      @Schema(description = "排序")
      private Integer sort;

      @Schema(description = "是否显示")
      private Integer isShow;

      @Schema(description = "创建时间")
      private LocalDateTime createTime;

      @Schema(description = "修改时间")
      private LocalDateTime updateTime;

      @Schema(description = "子菜单列表")
      @TableField(exist = false)
      private List<SysMenu> children;

      @Schema(description = "按钮列表")
      @TableField(exist = false)
      private List<MenuButton> buttons;
}
