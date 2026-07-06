package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.common.common.dto.response.app.AppVersionResponse;
import com.dr.driver.service.entity.AppVersion;
import com.dr.driver.service.mapper.AppVersionMapper;
import com.dr.driver.service.service.AppVersionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * App版本管理服务实现
 */
@Slf4j
@Service
public class AppVersionServiceImpl extends ServiceImpl<AppVersionMapper, AppVersion> implements AppVersionService {

    /**
     * 获取最新版本信息
     */
    @Override
    public AppVersionResponse getLatestVersion(String platform) {
        // 查询最新启用的版本
        LambdaQueryWrapper<AppVersion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AppVersion::getPlatform, platform)
               .eq(AppVersion::getStatus, 1)
               .orderByDesc(AppVersion::getCreateTime)
               .last("LIMIT 1");

        AppVersion version = this.getOne(wrapper);
        if (version == null) {
            return null;
        }

        AppVersionResponse response = new AppVersionResponse();
        response.setVersionCode(version.getVersionCode());
        response.setVersionName(version.getVersionName());
        response.setUpdateContent(version.getUpdateContent());
        response.setDownloadUrl(version.getDownloadUrl());
        response.setUpdateType(version.getUpdateType());
        response.setForceUpdate(version.getForceUpdate());
        response.setHasUpdate(1);

        return response;
    }

    /**
     * 检查是否有可用更新
     *
     * @param platform    平台：android/ios
     * @param currentVersion 当前版本号
     * @return 更新信息
     */
    @Override
    public AppVersionResponse checkUpdate(String platform, String currentVersion) {
        // 如果没有传入当前版本，直接返回最新版本
        if (!StringUtils.hasText(currentVersion)) {
            return getLatestVersion(platform);
        }

        // 查询最新版本
        LambdaQueryWrapper<AppVersion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AppVersion::getPlatform, platform)
               .eq(AppVersion::getStatus, 1)
               .orderByDesc(AppVersion::getCreateTime)
               .last("LIMIT 1");

        AppVersion latestVersion = this.getOne(wrapper);

        if (latestVersion == null) {
            AppVersionResponse response = new AppVersionResponse();
            response.setHasUpdate(0);
            return response;
        }

        // 比较版本号
        boolean hasUpdate = isNewVersion(latestVersion.getVersionCode(), currentVersion);

        AppVersionResponse response = new AppVersionResponse();
        response.setVersionCode(latestVersion.getVersionCode());
        response.setVersionName(latestVersion.getVersionName());
        response.setUpdateContent(latestVersion.getUpdateContent());
        response.setDownloadUrl(latestVersion.getDownloadUrl());
        response.setUpdateType(latestVersion.getUpdateType());
        response.setForceUpdate(latestVersion.getForceUpdate());
        // hasUpdate: 1-是最新版本，0-需要更新
        response.setHasUpdate(hasUpdate ? 0 : 1);

        // 如果不是最新版本，检查是否强制更新
        if (!hasUpdate && StringUtils.hasText(latestVersion.getMinVersion())) {
            boolean mustUpdate = isNewVersion(latestVersion.getMinVersion(), currentVersion);
            response.setForceUpdate(mustUpdate ? 1 : 0);
        }

        return response;
    }

    /**
     * 比较版本号，判断是否需要更新
     * 返回 true 表示 newVersion > currentVersion
     * 支持两种格式：1.1.1 或 111
     */
    private boolean isNewVersion(String newVersion, String currentVersion) {
        try {
            // 统一转换为纯数字格式比较
            String normalizedNew = normalizeVersion(newVersion);
            String normalizedCurrent = normalizeVersion(currentVersion);

            // 直接比较数字
            return Integer.compare(Integer.parseInt(normalizedNew), Integer.parseInt(normalizedCurrent)) > 0;
        } catch (Exception e) {
            log.error("版本号比较异常: newVersion={}, currentVersion={}", newVersion, currentVersion, e);
            return false;
        }
    }

    /**
     * 标准化版本号：将 1.1.1 转换为 111
     */
    private String normalizeVersion(String version) {
        if (version == null) {
            return "0";
        }
        // 如果已经是纯数字，直接返回
        if (version.matches("^\\d+$")) {
            return version;
        }
        // 如果是 x.x.x 格式，转换为纯数字
        if (version.matches("^\\d+\\.\\d+\\.\\d+$")) {
            String[] parts = version.split("\\.");
            return String.valueOf(
                Integer.parseInt(parts[0]) * 100 +
                Integer.parseInt(parts[1]) * 10 +
                Integer.parseInt(parts[2])
            );
        }
        // 其他格式尝试直接解析
        return version.replaceAll("[^\\d]", "");
    }

    /**
     * 分页查询版本列表
     */
    @Override
    public IPage<AppVersion> getVersionPage(int pageNum, int pageSize, String platform, Integer status) {
        Page<AppVersion> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AppVersion> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(platform)) {
            wrapper.eq(AppVersion::getPlatform, platform);
        }
        if (status != null) {
            wrapper.eq(AppVersion::getStatus, status);
        }

        wrapper.orderByDesc(AppVersion::getCreateTime);
        return this.page(page, wrapper);
    }
}