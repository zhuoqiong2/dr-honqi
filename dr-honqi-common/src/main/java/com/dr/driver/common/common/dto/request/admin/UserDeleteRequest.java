package com.dr.driver.common.common.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "删除用户请求")
public class UserDeleteRequest {

    @Schema(description = "用户ID")
    private Long id;
}

