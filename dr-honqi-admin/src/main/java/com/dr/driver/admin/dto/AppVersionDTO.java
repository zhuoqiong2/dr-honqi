package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * App版本管理DTO
 */
@Data
@Schema(description = "App版本管理")
public class AppVersionDTO {

    @Schema(description = "版本ID，修改时需要传入")
    private Long id;

    @NotBlank(message = "版本号不能为空")
    @Schema(description = "版本号（如：1.0.0 或 111）", required = true)
    private String versionCode;

    @NotBlank(message = "版本名称不能为空")
    @Schema(description = "版本名称（如：v1.0.0）", required = true)
    private String versionName;

    @NotBlank(message = "平台不能为空")
    @Schema(description = "平台：android/ios", required = true)
    private String platform;

    @Schema(description = "更新内容描述")
    private String updateContent;

    @NotBlank(message = "下载地址不能为空")
    @Schema(description = "下载地址", required = true)
    private String downloadUrl;

    @Schema(description = "更新类型：0-热更新(直接下载)，1-商城下载")
    private Integer updateType;

    @Schema(description = "强制更新：0-否，1-是")
    private Integer forceUpdate;

    @Schema(description = "最小支持版本（低于此版本必须更新）")
    private String minVersion;

    @Schema(description = "状态：0-禁用，1-启用")
    private Integer status;
}
