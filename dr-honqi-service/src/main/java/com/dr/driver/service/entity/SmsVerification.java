package com.dr.driver.service.entity;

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
 * 短信验证码记录表（含国家/地区代码）
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-06
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "短信验证码记录表")
public class SmsVerification implements Serializable {

    private static final long serialVersionUID=1L;

    @Schema(description = "记录ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "国家/地区代码：86=中国大陆，852=中国香港，853=中国澳门，886=中国台湾，1=美国等")
    private String countryCode;

    @Schema(description = "接收验证码的手机号（不含国家代码）")
    private String phone;

    @Schema(description = "短信验证码（6-8位数字）")
    private String verificationCode;

    @Schema(description = "验证码用途：register=注册认证，login=登录验证，resetPwd=密码重置，3=信息修改")
    private String smsType;

    @Schema(description = "短信发送平台（如腾讯云短信、阿里云短信）")
    private String sendPlatform;

    @Schema(description = "发送状态：0=发送中，1=发送成功，2=发送失败")
    private Integer sendStatus;

    @Schema(description = "验证码过期时间（默认5分钟）")
    private Integer expireTime;

    @Schema(description = "验证时间")
    private LocalDateTime verifyTime;

    @Schema(description = "发送/验证失败原因")
    private String failReason;

    @Schema(description = "记录创建时间")
    private LocalDateTime createTime;

    @Schema(description = "记录修改时间")
    private LocalDateTime updateTime;


}
