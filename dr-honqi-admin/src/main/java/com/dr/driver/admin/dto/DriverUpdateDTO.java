package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 司机信息更新DTO - 管理员可修改的字段
 */
@Data
@Schema(description = "司机信息更新DTO")
public class DriverUpdateDTO {

    @NotNull(message = "司机ID不能为空")
    @Schema(description = "司机ID")
    private Long id;

    @Schema(description = "账户状态（0=禁用，1=正常）")
    private Integer accountStatus;

    @Schema(description = "登录状态（0=禁用，1=正常）")
    private Integer loginStatus;
}
