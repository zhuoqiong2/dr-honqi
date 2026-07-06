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
 * 后台角色表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-10
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "后台角色表")
public class SysRole implements Serializable {

    private static final long serialVersionUID=1L;

    @Schema(description = "角色ID")
    @TableId(value = "role_id", type = IdType.AUTO)
    private Long roleId;

    @Schema(description = "角色名称（如“超级管理员”）")
    private String roleName;

    @Schema(description = "角色编码（如“ADMIN_SUPER”，唯一）")
    private String roleCode;

    @Schema(description = "角色描述")
    private String description;

    @Schema(description = "排序（数字越小越靠前）")
    private Integer sort;

    @Schema(description = "状态：0=禁用，1=正常")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;


}
