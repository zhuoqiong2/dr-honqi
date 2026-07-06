package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

/**
 * App版本上传DTO
 */
@Data
@Schema(description = "App版本上传")
public class AppVersionUploadDTO {

    @Schema(description = "wgt文件", required = true)
    private MultipartFile file;

    @Schema(description = "更新内容描述")
    private String updateContent;

    @Schema(description = "更新类型：0-热更新(直接下载)，1-商城下载")
    private Integer updateType;

    @Schema(description = "强制更新：0-否，1-是")
    private Integer forceUpdate;

    @Schema(description = "最小支持版本")
    private String minVersion;
}