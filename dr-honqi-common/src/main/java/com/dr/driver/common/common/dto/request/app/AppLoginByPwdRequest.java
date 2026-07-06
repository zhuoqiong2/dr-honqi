package com.dr.driver.common.common.dto.request.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
@Schema(description = "账号密码登录请求")
public class AppLoginByPwdRequest {

    @Schema(description = "登录账号：可以是手机号或用户名")
    @NotBlank(message = "账号不能为空")
    private String account;

    @NotBlank(message = "密码不能为空")
    @Schema(description = "登录密码")
    private String password;
}

