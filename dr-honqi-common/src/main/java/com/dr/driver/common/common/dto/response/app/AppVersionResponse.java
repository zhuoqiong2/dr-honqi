package com.dr.driver.common.common.dto.response.app;

import lombok.Data;

import java.io.Serializable;

/**
 * App版本响应DTO
 */
@Data
public class AppVersionResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 最新版本号
     */
    private String versionCode;

    /**
     * 版本名称
     */
    private String versionName;

    /**
     * 更新内容
     */
    private String updateContent;

    /**
     * 下载地址
     */
    private String downloadUrl;

    /**
     * 更新类型：0-热更新(直接下载)，1-商城下载
     */
    private Integer updateType;

    /**
     * 是否强制更新：0-否，1-是
     */
    private Integer forceUpdate;

    /**
     * 是否最新版本：1-是最新版本，0-需要更新
     */
    private Integer hasUpdate;
}
