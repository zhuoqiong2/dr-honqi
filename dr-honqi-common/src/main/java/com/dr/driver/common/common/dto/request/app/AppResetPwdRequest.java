package com.dr.driver.common.common.dto.request.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
@Schema(description = "重置密码请求")
public class AppResetPwdRequest {

    @NotBlank(message = "国家/地区代码")
    @Schema(description = "国家/地区代码，86=中国大陆，852=中国香港")
    private String countryCode;

    @NotBlank(message = "手机号不能为")
    @Schema(description = "司机手机号")
    private String phone;

    @NotBlank(message = "验证码不能为")
    @Schema(description = "短信验证码")
    private String code;

    @NotBlank(message = "新密码不能为")
    @Schema(description = "新登录密码")
    private String newPassword;
}

