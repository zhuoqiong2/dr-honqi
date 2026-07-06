package com.dr.driver.common.common.dto.request.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
@Schema(description = "发送短信验证码请求")
public class SendSmsRequest {

    @NotBlank(message = "国家/地区代码")
    @Schema(description = "国家/地区代码，+86=中国大陆，+852=中国香港")
    private String countryCode;

    @NotBlank(message = "手机号不能为")
    @Schema(description = "手机号")
    private String phone;

    @NotBlank(message = "验证码类型不能为")
    @Schema(description = "验证码类型（register/login/resetPwd）")
    private String type;
}
