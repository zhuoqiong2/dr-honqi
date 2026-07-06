package com.dr.driver.service.entity.admin;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 后台权限表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-10
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "后台权限表")
public class SysPermission implements Serializable {

    private static final long serialVersionUID=1L;

    @Schema(description = "权限ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "权限名称（如“订单管理-查看”）")
    private String permName;

    @Schema(description = "权限编码（如“order:view”，唯一）")
    private String permCode;

    @Schema(description = "权限类型：0=菜单权限，1=按钮权限，2=接口权限")
    private Integer permType;

    @Schema(description = "父权限ID（0=顶级权限）")
    private Long parentId;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "状态：0=禁用，1=正常")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;


}
