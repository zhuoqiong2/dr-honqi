package com.dr.driver.common.common.dto.request.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.time.LocalDate;

@Data
@Schema(description = "注册请求")
public class AppRegisterRequest {

    @NotBlank(message = "用户名不能为空")
    @Pattern(regexp = "^[a-zA-Z0-9]+$", message = "用户名只能使用英文或数字")
    @Size(min = 4, max = 20, message = "用户名长度4-20个字符")
    @Schema(description = "登录账号")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Pattern(regexp = "^[a-zA-Z0-9]+$", message = "密码只能使用英文或数字")
    @Size(min = 6, max = 20, message = "密码长度6-20个字符")
    @Schema(description = "登录密码")
    private String password;

    @Schema(description = "国家/地区代码，86=中国大陆，852=中国香港")
    private String countryCode;

    @NotBlank(message = "手机号不能为空")
    @Schema(description = "司机手机号")
    private String phone;

    @Schema(description = "司机邮箱")
    private String email;

    @NotBlank(message = "验证码不能为空")
    @Schema(description = "短信验证码")
    private String smsCode;

    @Schema(description = "司机真实姓名")
    private String realName;

    @Schema(description = "身份证号")
    private String idCard;

    @Schema(description = "昵称")
    private String nickName;

    @Schema(description = "头像")
    private String avatar;

    @Schema(description = "驾驶证号")
    private String licenseNo;

    @Schema(description = "准驾车型")
    private String licenseType;

    @Schema(description = "驾驶证有效期")
    private LocalDate licenseExpireTime;

    @Schema(description = "驾驶证明照片URL")
    private String licensePhotoUrl;

}