package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 司机信息表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("driver_user")
@Schema(description = "司机信息表")
public class DriverUser implements Serializable {

    private static final long serialVersionUID=1L;

    @Schema(description = "司机ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

//    @Schema(description = "司机系统认证ID")
//    private String authId;

//    @Schema(description = "司机中文名")
//    private String zhName;
//
//    @Schema(description = "司机英文名")
//    private String engName;

    @Schema(description = "司机电话")
    private String phone;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "密码")
    private String password;

    @Schema(description = "密码盐值")
    private String salt;

    @Schema(description = "昵称")
    private String nickName;

    @Schema(description = "头像")
    private String avatar;

    @Schema(description = "真实姓名")
    private String realName;

    @Schema(description = "身份证号")
    private String idCard;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "国家代码")
    private String countryCode;

    @Schema(description = "驾驶证号")
    private String licenseNo;

    @Schema(description = "驾驶证类型")
    private String licenseType;

    @Schema(description = "驾驶证过期时间")
    private LocalDate licenseExpireTime;

    @Schema(description = "驾驶证照片URL")
    private String licensePhotoUrl;

    @Schema(description = "账号状态（0=禁用，1=正常）")
    private Integer accountStatus;

    @Schema(description = "登录状态（0=禁用，1=正常）")
    private Integer loginStatus;

//    @Schema(description = "状态")
//    private Integer status;


    @Schema(description = "等级层级默认为 1-级")
    private Integer level;

    @Schema(description = "总积分")
    private Integer pointsTotal;

    @Schema(description = "剩余总积分")
    private Integer currentPointsTotal;

    @Schema(description = "使用总积分")
    private Integer usePointsTotal;

    @Schema(description = "钱包总金额")
    private BigDecimal walletAmountTotal;

    @Schema(description = "充值总金额")
    private BigDecimal rechargeAmountTotal;

    @Schema(description = "提现总金额")
    private BigDecimal withdrawAmountTotal;

    @Schema(description = "rwb余额")
    private BigDecimal rwbBalance;

    @Schema(description = "已使用rwb数量")
    private BigDecimal rwbUsedBalance;

    @Schema(description = "可使用电量度数")
    private BigDecimal availableKwh;

    @Schema(description = "已使用电量度数")
    private BigDecimal usedKwh;

//    @Schema(description = "冻结金额")
//    private BigDecimal frozenAmount;

    @Schema(description = "司机个人素质总评分")
    private BigDecimal scoreRatingTotal;

    @Schema(description = "总公里数")
    private BigDecimal mileageTotal;

    @Schema(description = "打表总金额")
    private BigDecimal posAmountTotal;

    @Schema(description = "租车次数")
    private Integer carRentalCount;

    @Schema(description = "租车状态，0-未租车，1-租车中")
    private Integer carStatus;

    @Schema(description = "最后登录时间")
    private LocalDateTime lastLoginTime;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;

    @Schema(description = "人脸认证状态（0=未认证，1=已认证）")
    private Integer faceVerified;

    @Schema(description = "人脸图片路径")
    private String faceUrl;


    private LocalDateTime faceUpdatedAt;



}
