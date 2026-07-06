package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.admin.dto.AppVersionDTO;
import com.dr.driver.admin.dto.AppVersionPageDTO;
import com.dr.driver.admin.dto.AppVersionUploadDTO;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.util.PageUtil;
import com.dr.driver.service.entity.AppVersion;
import com.dr.driver.service.service.AppVersionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/**
 * 后台管理 - App版本管理
 */
@Slf4j
@RestController
@RequestMapping("/appVersion")
@Tag(name = "后台管理-App版本管理")
@RequiredArgsConstructor
public class AppVersionManageController {

    private final AppVersionService appVersionService;

    // wgt文件上传目录，配置在application.yml中
    @Value("${app.version.upload-path:/opt/dragonrise/web}")
    private String uploadPath;

    // 访问基础URL，配置在application.yml中
    @Value("${app.version.base-url:http://43.154.53.199:3000}")
    private String baseUrl;

    @PostMapping("/list")
    @Operation(summary = "查询版本列表")
    @TokenRequired
    @RequirePermission("system:appVersion:list")
    public ApiResult<IPage<AppVersion>> list(@Validated @RequestBody AppVersionPageDTO pageDTO) {
        Page<AppVersion> page = PageUtil.createPage(pageDTO.getPage(), pageDTO.getPageSize());
        LambdaQueryWrapper<AppVersion> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(pageDTO.getPlatform())) {
            wrapper.eq(AppVersion::getPlatform, pageDTO.getPlatform());
        }
        if (pageDTO.getStatus() != null) {
            wrapper.eq(AppVersion::getStatus, pageDTO.getStatus());
        }

        wrapper.orderByDesc(AppVersion::getCreateTime);
        IPage<AppVersion> result = appVersionService.page(page, wrapper);
        return ApiResult.success(result);
    }

    @GetMapping("/detail")
    @Operation(summary = "获取版本详情")
    @TokenRequired
    @RequirePermission("system:appVersion:list")
    public ApiResult<AppVersion> detail(@Parameter(description = "版本ID") @RequestParam Long id) {
        AppVersion version = appVersionService.getById(id);
        if (version == null) {
            return ApiResult.fail(400, "版本不存在");
        }
        return ApiResult.success(version);
    }

    @PostMapping("/update")
    @Operation(summary = "修改版本")
    @TokenRequired
    public ApiResult<String> update(@Validated @RequestBody AppVersionDTO dto) {
        if (dto.getId() == null) {
            return ApiResult.fail(400, "版本ID不能为空");
        }

        AppVersion existVersion = appVersionService.getById(dto.getId());
        if (existVersion == null) {
            return ApiResult.fail(400, "版本不存在");
        }

        // 检查平台+版本号是否与其他记录重复
        if (!existVersion.getVersionCode().equals(dto.getVersionCode()) ||
            !existVersion.getPlatform().equals(dto.getPlatform())) {
            LambdaQueryWrapper<AppVersion> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(AppVersion::getPlatform, dto.getPlatform())
                   .eq(AppVersion::getVersionCode, dto.getVersionCode())
                   .ne(AppVersion::getId, dto.getId());
            if (appVersionService.count(wrapper) > 0) {
                return ApiResult.fail(400, "该平台下已存在相同版本号");
            }
        }

        existVersion.setVersionCode(dto.getVersionCode());
        existVersion.setVersionName(dto.getVersionName());
        existVersion.setPlatform(dto.getPlatform());
        existVersion.setUpdateContent(dto.getUpdateContent());
        existVersion.setDownloadUrl(dto.getDownloadUrl());
        existVersion.setUpdateType(dto.getUpdateType() != null ? dto.getUpdateType() : 0);
        existVersion.setForceUpdate(dto.getForceUpdate() != null ? dto.getForceUpdate() : 0);
        existVersion.setMinVersion(dto.getMinVersion());
        if (dto.getStatus() != null) {
            existVersion.setStatus(dto.getStatus());
        }

        boolean success = appVersionService.updateById(existVersion);
        if (!success) {
            return ApiResult.fail(400, "修改失败");
        }
        return ApiResult.success("修改成功");
    }

    @PostMapping("/status")
    @Operation(summary = "启用/禁用版本")
    @TokenRequired
    public ApiResult<String> updateStatus(
            @Parameter(description = "版本ID") @RequestParam Long id,
            @Parameter(description = "状态：0-禁用，1-启用") @RequestParam Integer status) {

        AppVersion version = appVersionService.getById(id);
        if (version == null) {
            return ApiResult.fail(400, "版本不存在");
        }

        version.setStatus(status);
        boolean success = appVersionService.updateById(version);
        if (!success) {
            return ApiResult.fail(400, "操作失败");
        }
        return ApiResult.success(status == 1 ? "启用成功" : "禁用成功");
    }

    /**
     * 上传wgt文件，返回下载链接（不创建版本记录）
     * 文件名格式：{版本号}.wgt，如 100.wgt、android-100.wgt
     */
    @PostMapping("/uploadFile")
    @Operation(summary = "上传wgt文件，返回下载链接")
    @TokenRequired
    public ApiResult<String> uploadFile(@Validated AppVersionUploadDTO dto) {

        // 1. 验证文件
        if (dto.getFile() == null || dto.getFile().isEmpty()) {
            return ApiResult.fail(400, "文件不能为空");
        }

        String originalFilename = dto.getFile().getOriginalFilename();
        String fileExt = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            fileExt = originalFilename.substring(originalFilename.lastIndexOf(".") + 1).toLowerCase();
        }

        // 2. 验证文件类型（只支持 wgt）
        if (!"wgt".equals(fileExt)) {
            return ApiResult.fail(400, "只支持.wgt格式的文件");
        }

        // 3. 从文件名提取版本号和平台
        String fileNameWithoutExt = originalFilename.substring(0, originalFilename.lastIndexOf("."));

        // 提取平台
        String platform = "android"; // 默认android
        String versionCode = fileNameWithoutExt;

        // 如果文件名前缀包含 android 或 ios
        if (fileNameWithoutExt.toLowerCase().startsWith("android-")) {
            platform = "android";
            versionCode = fileNameWithoutExt.substring(8).trim();
        } else if (fileNameWithoutExt.toLowerCase().startsWith("ios-")) {
            platform = "ios";
            versionCode = fileNameWithoutExt.substring(4).trim();
        } else if (fileNameWithoutExt.toLowerCase().startsWith("v")) {
            versionCode = fileNameWithoutExt.substring(1).trim();
        }

        // 如果是 x.x.x 格式，转换为纯数字（如 1.0.0 -> 100）
        if (versionCode.matches("^\\d+\\.\\d+\\.\\d+$")) {
            String[] parts = versionCode.split("\\.");
            versionCode = String.valueOf(
                Integer.parseInt(parts[0]) * 100 +
                Integer.parseInt(parts[1]) * 10 +
                Integer.parseInt(parts[2])
            );
        }

        // 验证版本号格式（纯数字）
        if (!versionCode.matches("^\\d+$")) {
            return ApiResult.fail(400, "文件名格式不正确，请使用 {平台}-{版本号}.wgt 格式，如 android-100.wgt 或 ios-100.wgt");
        }

        try {
            // 确保上传目录存在
            File uploadDir = new File(uploadPath);
            if (!uploadDir.exists()) {
                uploadDir.mkdirs();
            }

            // 生成存储文件名（平台_版本号_随机数.wgt）
            String newFileName = platform + "_" + versionCode + "_" + UUID.randomUUID().toString().substring(0, 8) + ".wgt";
            File destFile = new File(uploadPath, newFileName);
            dto.getFile().transferTo(destFile);

            log.info("App安装包上传成功: {}, 平台: {}, 版本号: {}", destFile.getAbsolutePath(), platform, versionCode);

            // 构建下载URL
            String downloadUrl = baseUrl + "/wgt/" + newFileName;

            return ApiResult.success(downloadUrl);

        } catch (IOException e) {
            log.error("文件上传失败: {}", e.getMessage(), e);
            return ApiResult.fail(500, "文件上传失败: " + e.getMessage());
        } catch (Exception e) {
            log.error("上传失败: {}", e.getMessage(), e);
            return ApiResult.fail(500, "上传失败: " + e.getMessage());
        }
    }

    /**
     * 创建版本记录
     */
    @PostMapping("/create")
    @Operation(summary = "创建版本")
    @TokenRequired
    public ApiResult<String> create(@Validated @RequestBody AppVersionDTO dto) {
        // 检查平台+版本号是否已存在
        LambdaQueryWrapper<AppVersion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AppVersion::getPlatform, dto.getPlatform())
               .eq(AppVersion::getVersionCode, dto.getVersionCode());
        if (appVersionService.count(wrapper) > 0) {
            return ApiResult.fail(400, "该平台下已存在相同版本号");
        }

        // 创建版本记录
        AppVersion version = new AppVersion();
        version.setVersionCode(dto.getVersionCode());
        version.setVersionName(dto.getVersionName());
        version.setPlatform(dto.getPlatform());
        version.setUpdateContent(dto.getUpdateContent());
        version.setDownloadUrl(dto.getDownloadUrl());
        version.setUpdateType(dto.getUpdateType() != null ? dto.getUpdateType() : 0);
        version.setForceUpdate(dto.getForceUpdate() != null ? dto.getForceUpdate() : 0);
        version.setMinVersion(dto.getMinVersion());
        version.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);

        boolean success = appVersionService.save(version);
        if (!success) {
            return ApiResult.fail(400, "创建失败");
        }

        log.info("App版本创建成功: versionCode={}, platform={}, downloadUrl={}",
                dto.getVersionCode(), dto.getPlatform(), dto.getDownloadUrl());
        return ApiResult.success("创建成功");
    }

    /**
     * 上传wgt文件并创建版本
     * 文件名格式：{版本号}.wgt，如 100.wgt、android-100.wgt
     * 同时完成：文件上传 + 版本记录创建
     */
    @PostMapping("/upload")
    @Operation(summary = "上传wgt文件并创建版本")
    @TokenRequired
    public ApiResult<String> uploadAndCreate(@Validated AppVersionUploadDTO dto) {

        // 1. 验证文件
        if (dto.getFile() == null || dto.getFile().isEmpty()) {
            return ApiResult.fail(400, "文件不能为空");
        }

        String originalFilename = dto.getFile().getOriginalFilename();
        String fileExt = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            fileExt = originalFilename.substring(originalFilename.lastIndexOf(".") + 1).toLowerCase();
        }

        // 2. 验证文件类型（只支持 wgt）
        if (!"wgt".equals(fileExt)) {
            return ApiResult.fail(400, "只支持.wgt格式的文件");
        }

        // 3. 从文件名提取版本号和平台
        // 格式1: android-100.wgt -> 平台: android, 版本号: 100
        // 格式2: ios-101.wgt -> 平台: ios, 版本号: 101
        // 格式3: 100.wgt -> 需要根据文件名判断或默认
        String fileNameWithoutExt = originalFilename.substring(0, originalFilename.lastIndexOf("."));

        // 提取平台
        String platform = "android"; // 默认android
        String versionCode = fileNameWithoutExt;

        // 如果文件名前缀包含 android 或 ios
        if (fileNameWithoutExt.toLowerCase().startsWith("android-")) {
            platform = "android";
            versionCode = fileNameWithoutExt.substring(8).trim(); // 去掉 "android-"
        } else if (fileNameWithoutExt.toLowerCase().startsWith("ios-")) {
            platform = "ios";
            versionCode = fileNameWithoutExt.substring(4).trim(); // 去掉 "ios-"
        } else if (fileNameWithoutExt.toLowerCase().startsWith("v")) {
            // 如果以 v 开头，如 v100.wgt
            versionCode = fileNameWithoutExt.substring(1).trim();
        }

        // 如果是 x.x.x 格式，转换为纯数字（如 1.0.0 -> 100）
        if (versionCode.matches("^\\d+\\.\\d+\\.\\d+$")) {
            String[] parts = versionCode.split("\\.");
            versionCode = String.valueOf(
                Integer.parseInt(parts[0]) * 100 +
                Integer.parseInt(parts[1]) * 10 +
                Integer.parseInt(parts[2])
            );
        }

        // 验证版本号格式（纯数字）
        if (!versionCode.matches("^\\d+$")) {
            return ApiResult.fail(400, "文件名格式不正确，请使用 {平台}-{版本号}.wgt 格式，如 android-100.wgt 或 ios-100.wgt");
        }

        // 4. 检查平台+版本号是否已存在
        LambdaQueryWrapper<AppVersion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AppVersion::getPlatform, platform)
               .eq(AppVersion::getVersionCode, versionCode);
        if (appVersionService.count(wrapper) > 0) {
            return ApiResult.fail(400, "该平台下已存在相同版本号: " + versionCode);
        }

        // 5. 自动生成版本名称
        String versionName = "v" + versionCode;

        try {
            // 6. 确保上传目录存在
            File uploadDir = new File(uploadPath);
            if (!uploadDir.exists()) {
                uploadDir.mkdirs();
            }

            // 7. 生成存储文件名（平台_版本号_随机数.wgt）
            String newFileName = platform + "_" + versionCode + "_" + UUID.randomUUID().toString().substring(0, 8) + ".wgt";
            File destFile = new File(uploadPath, newFileName);
            dto.getFile().transferTo(destFile);

            log.info("App安装包上传成功: {}, 平台: {}, 版本号: {}", destFile.getAbsolutePath(), platform, versionCode);

            // 8. 构建下载URL
            String downloadUrl = baseUrl + "/wgt/" + newFileName;

            // 9. 创建版本记录
            AppVersion version = new AppVersion();
            version.setVersionCode(versionCode);
            version.setVersionName(versionName);
            version.setPlatform(platform);
            version.setUpdateContent(dto.getUpdateContent());
            version.setDownloadUrl(downloadUrl);
            version.setUpdateType(dto.getUpdateType() != null ? dto.getUpdateType() : 0);
            version.setForceUpdate(dto.getForceUpdate() != null ? dto.getForceUpdate() : 0);
            version.setMinVersion(dto.getMinVersion());
            version.setStatus(1);

            boolean success = appVersionService.save(version);
            if (!success) {
                // 删除已上传的文件
                destFile.delete();
                return ApiResult.fail(400, "创建版本记录失败");
            }

            log.info("App版本创建成功: versionCode={}, platform={}, downloadUrl={}",
                    versionCode, platform, downloadUrl);
            return ApiResult.success("版本上传成功，版本号：" + versionCode + "，下载地址：" + downloadUrl);

        } catch (IOException e) {
            log.error("文件上传失败: {}", e.getMessage(), e);
            return ApiResult.fail(500, "文件上传失败: " + e.getMessage());
        } catch (Exception e) {
            log.error("创建版本失败: {}", e.getMessage(), e);
            return ApiResult.fail(500, "创建版本失败: " + e.getMessage());
        }
    }

    /**
     * 删除版本记录，同时删除本地文件
     */
    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除版本")
    @TokenRequired
    public ApiResult<String> delete(@PathVariable Long id) {
        // 1. 查询版本记录
        AppVersion version = appVersionService.getById(id);
        if (version == null) {
            return ApiResult.fail(404, "版本记录不存在");
        }

        // 2. 删除本地文件
        String downloadUrl = version.getDownloadUrl();
        if (StringUtils.hasText(downloadUrl)) {
            try {
                // 从下载URL提取文件名
                String fileName = downloadUrl.substring(downloadUrl.lastIndexOf("/") + 1);
                File file = new File(uploadPath, fileName);
                if (file.exists()) {
                    boolean deleted = file.delete();
                    log.info("删除App版本文件: {}, 结果: {}", fileName, deleted);
                }
            } catch (Exception e) {
                log.error("删除版本文件失败: {}", e.getMessage(), e);
                // 文件删除失败不影响记录删除
            }
        }

        // 3. 删除数据库记录
        boolean success = appVersionService.removeById(id);
        if (!success) {
            return ApiResult.fail(400, "删除失败");
        }

        log.info("App版本删除成功: id={}, versionCode={}", id, version.getVersionCode());
        return ApiResult.success("删除成功");
    }
}
