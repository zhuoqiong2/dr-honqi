package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * App版本管理实体
 */
@Data
@TableName("app_version")
public class AppVersion implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 版本号（如：1.0.0）
     */
    private String versionCode;

    /**
     * 版本名称（如：v1.0.0）
     */
    private String versionName;

    /**
     * 平台：android/ios
     */
    private String platform;

    /**
     * 更新内容描述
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
     * 强制更新：0-否，1-是
     */
    private Integer forceUpdate;

    /**
     * 最小支持版本（低于此版本必须更新）
     */
    private String minVersion;

    /**
     * 状态：0-禁用，1-启用
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
