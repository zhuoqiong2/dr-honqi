package com.dr.driver.service.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.common.common.dto.response.app.AppVersionResponse;
import com.dr.driver.service.entity.AppVersion;

/**
 * App版本管理服务接口
 */
public interface AppVersionService extends IService<AppVersion> {

    /**
     * 获取最新版本信息
     * @param platform 平台：android/ios
     * @return 最新版本信息
     */
    AppVersionResponse getLatestVersion(String platform);

    /**
     * 检查是否有可用更新
     * @param platform 平台：android/ios
     * @param currentVersion 当前App版本号
     * @return 更新信息
     */
    AppVersionResponse checkUpdate(String platform, String currentVersion);

    /**
     * 分页查询版本列表
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @param platform 平台
     * @param status 状态
     * @return 分页结果
     */
    IPage<AppVersion> getVersionPage(int pageNum, int pageSize, String platform, Integer status);
}