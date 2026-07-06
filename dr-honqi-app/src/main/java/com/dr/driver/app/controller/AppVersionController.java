package com.dr.driver.app.controller;

import com.dr.driver.common.common.dto.response.app.AppVersionResponse;
import com.dr.driver.service.service.AppVersionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * App版本管理接口
 */
@Slf4j
@RestController
@RequestMapping("/version")
@Tag(name = "App版本管理")
public class AppVersionController {

    @Autowired
    private AppVersionService appVersionService;

    /**
     * 检查App更新
     * @param platform 平台：android/ios
     * @param version 当前App版本号（如：1.0.0）
     */
    @GetMapping("/check")
    @Operation(summary = "检查App更新", description = "传入当前版本号，返回是否有新版本")
    public AppVersionResponse checkUpdate(
            @Parameter(description = "平台：android/ios") @RequestParam String platform,
            @Parameter(description = "当前版本号，如：1.0.0") @RequestParam(required = false) String version) {

        log.info("检查App更新，platform: {}, currentVersion: {}", platform, version);
        return appVersionService.checkUpdate(platform, version);
    }

    /**
     * 获取最新版本信息
     */
    @GetMapping("/latest")
    @Operation(summary = "获取最新版本")
    public AppVersionResponse getLatestVersion(
            @Parameter(description = "平台：android/ios") @RequestParam String platform) {

        log.info("获取最新版本，platform: {}", platform);
        return appVersionService.getLatestVersion(platform);
    }
}
