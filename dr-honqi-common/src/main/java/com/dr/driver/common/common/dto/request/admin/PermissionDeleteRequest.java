package com.dr.driver.common.common.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "删除权限请求")
public class PermissionDeleteRequest {

    @Schema(description = "权限ID")
    private Long id;
}

