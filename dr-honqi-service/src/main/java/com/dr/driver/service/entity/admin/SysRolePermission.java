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
 * 角色-权限关联表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-10
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "角色-权限关联表")
public class SysRolePermission implements Serializable {

    private static final long serialVersionUID=1L;

    @Schema(description = "关联ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "角色ID（外键→admin_role.role_id）")
    private Long roleId;

    @Schema(description = "权限ID（外键→admin_permission.perm_id）")
    private Long permId;

    @Schema(description = "关联创建时间")
    private LocalDateTime createTime;


}
