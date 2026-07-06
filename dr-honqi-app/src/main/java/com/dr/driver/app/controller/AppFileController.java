package com.dr.driver.app.controller;

import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.service.service.UploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/file")
@Tag(name = "文件上传")
@RequiredArgsConstructor
public class AppFileController {

    private final UploadService uploadService;

    /**
     * 上传头像
     */
    @PostMapping("/uploadAvatar")
    @Operation(summary = "文件上传")
    public AppResult<Map<String, String>> uploadAvatar(@RequestParam MultipartFile file) {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(401, "未登录");
        }

        if (file == null || file.isEmpty()) {
            return AppResult.fail(400, "文件不能为空");
        }

        try {
            String dist = "avatar/" + userId;
            CommonResponse<Object> resp = uploadService.uploadFile(file, dist);
            if (resp != null && resp.getCode() == 1 && resp.getData() instanceof Map) {
                Object urlObj = ((Map<?, ?>) resp.getData()).get("url");
                if (urlObj != null) {
                    Map<String, String> result = new HashMap<>();
                    result.put("avatarUrl", urlObj.toString());
                    log.info("用户 {} 上传头像成功，URL: {}", userId, urlObj);
                    return AppResult.success(result);
                }
            }
            log.error("用户 {} 上传头像失败，响应: {}", userId, resp);
            return AppResult.fail(500, "上传失败");
        } catch (Exception e) {
            log.error("用户 {} 上传头像异常: {}", userId, e.getMessage(), e);
            return AppResult.fail(500, "上传异常");
        }
    }
}
