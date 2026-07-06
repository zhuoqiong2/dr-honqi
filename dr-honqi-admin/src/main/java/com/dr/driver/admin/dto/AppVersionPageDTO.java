package com.dr.driver.admin.dto;

import com.dr.driver.common.common.dto.PageLimit;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * App版本分页查询DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppVersionPageDTO extends PageLimit {

    @Schema(description = "平台：android/ios")
    private String platform;

    @Schema(description = "状态：0-禁用，1-启用")
    private Integer status;

}