package com.dr.driver.admin.dto;

import com.dr.driver.common.common.dto.PageLimit;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 司机管理分页DTO
 */
@Data
public class DriverPageDTO extends PageLimit {

    @Schema(description = "用户名（模糊查询）")
    private String username;

    @Schema(description = "昵称（模糊查询）")
    private String nickName;

    @Schema(description = "司机手机号（模糊查询）")
    private String phoneNumber;

    @Schema(description = "账号状态：0-禁用，1-正常")
    private Integer accountStatus;

    @Schema(description = "登录状态：0-禁用，1-正常")
    private Integer loginStatus;

    @Schema(description = "是否人脸识别通过：0-否，1-是")
    private Integer faceVerified;

    @Schema(description = "创建开始时间")
    private LocalDateTime createTimeStart;

    @Schema(description = "创建结束时间")
    private LocalDateTime createTimeEnd;

    @Schema(description = "RWB余额最小值")
    private BigDecimal rwbBalanceMin;

    @Schema(description = "RWB余额最大值")
    private BigDecimal rwbBalanceMax;

    @Schema(description = "RWB使用余额最小值")
    private BigDecimal rwbUsedBalanceMin;

    @Schema(description = "RWB使用余额最大值")
    private BigDecimal rwbUsedBalanceMax;

}