package com.dr.driver.common.common.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "角色查询请求")
public class RoleQueryRequest {

    @Schema(description = "角色名称（模糊查询）")
    private String roleName;

    @Schema(description = "角色编码（模糊查询）")
    private String roleCode;

    @Schema(description = "状态：0=禁用，1=正常")
    private Integer status;
}

