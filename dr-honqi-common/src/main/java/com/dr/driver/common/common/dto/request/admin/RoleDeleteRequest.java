package com.dr.driver.common.common.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "删除角色请求")
public class RoleDeleteRequest {

    @Schema(description = "角色ID")
    private Long id;
}

