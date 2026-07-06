package com.dr.driver.common.common.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
@Schema(description = "后台管理员修改密码请求")
public class AdminUpdatePasswordRequest {

    @NotBlank(message = "旧密码不能为")
    @Schema(description = "旧密码")
    private String oldPassword;

    @NotBlank(message = "新密码不能为")
    @Schema(description = "新密码")
    private String newPassword;
}

