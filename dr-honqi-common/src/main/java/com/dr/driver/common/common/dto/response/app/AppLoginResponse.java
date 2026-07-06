package com.dr.driver.common.common.dto.response.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Schema(description = "登录响应")
public class AppLoginResponse {

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "真实姓名")
    private String realName;

    @Schema(description = "昵称")
    private String nickName;

    @Schema(description = "头像")
    private String avatar;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "访问令牌")
    private String token;

    @Schema(description = "刷新令牌")
    private String refreshToken;

    @Schema(description = "等级层级")
    private Integer level;

    @Schema(description = "等级层级名称")
    private String levelName;

    @Schema(description = "总积分")
    private Integer pointsTotal;

    @Schema(description = "剩余总积分")
    private Integer currentPointsTotal;

    @Schema(description = "使用总积分")
    private Integer usePointsTotal;

    @Schema(description = "钱包总金额")
    private BigDecimal walletAmountTotal;

    @Schema(description = "rwb余额")
    private BigDecimal rwbBalance;

    @Schema(description = "司机个人素质总评分")
    private BigDecimal scoreRatingTotal;

    @Schema(description = "总公里数")
    private BigDecimal mileageTotal;

    @Schema(description = "打表总金额")
    private BigDecimal posAmountTotal;

    @Schema(description = "租车次数")
    private Integer carRentalCount;

    @Schema(description = "人脸识别绑定状态（0=未绑定，1=已绑定）")
    private Integer faceVerified;

    @Schema(description = "是否首次登录（0=否，1=是）")
    private Integer firstLogin;
}

