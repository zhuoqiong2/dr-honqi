package com.dr.driver.app.controller;

import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.common.dto.request.app.FaceImageRequest;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.service.service.FaceRecognitionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * 人脸识别控制器
 * 提供人脸注册和识别的API接口
 */
@Slf4j
@RestController
@RequestMapping("/face")
@Tag(name = "人脸识别")
@RequiredArgsConstructor
public class AppFaceRecognitionController {

    private final FaceRecognitionService faceRecognitionService;


    /**
     * 识别人脸（支持JSON格式）
     */
    @PostMapping("/recognize/json")
    @Operation(summary = "识别检测人脸（JSON格式）")
    public AppResult<Object> recognizeFaceJson(@Validated @RequestBody FaceImageRequest request) {
        try {
            // 兼容 data URL 格式 (如 data:image/jpeg;base64,xxx) 和纯 Base64 格式
            String base64String = request.getFaceImage();
            if (base64String != null && base64String.contains(",")) {
                base64String = base64String.split(",")[1];
            }
            // 将BASE64字符串转换为byte数组
            byte[] imageBytes = java.util.Base64.getDecoder().decode(base64String);

            // 调用人脸识别服务
            Map<String, Object> result = faceRecognitionService.recognizeFace(imageBytes);
            if ((boolean) result.get("success")) {
                return AppResult.success(result);
            } else {
                return AppResult.fail(ResultCodeEnum.FACE_RECOGNITION_FAILED.getCode(), result.get("error").toString());
            }
        } catch (Exception e) {
            log.error("人脸识别失败: {}", e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR.getCode(), "人脸识别失败");
        }
    }

    /**
     * 人脸注册（支持JSON格式）
     */
    @PostMapping("/register/json")
    @Operation(summary = "人脸注册（JSON格式）")
    public AppResult<Object> faceRegisterJson(@Validated @RequestBody FaceImageRequest request) {
        try {
            // 获取当前登录用户ID
            Long userId = AppUserContext.getCurrentUserId();
            if (userId == null) {
                return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
            }

            // 打印入参日志
            String rawImage = request.getFaceImage();
            log.info("人脸注册入参 - userId:{}, imageType:{}, imageLength:{}",
                    userId, request.getImageType(), rawImage != null ? rawImage.length() : 0);

            // 兼容 data URL 格式 (如 data:image/jpeg;base64,xxx) 和纯 Base64 格式
            if (rawImage != null && rawImage.contains(",")) {
                rawImage = rawImage.split(",")[1];
            }
            // 将BASE64字符串转换为InputStream
            java.io.ByteArrayInputStream inputStream = new java.io.ByteArrayInputStream(
                java.util.Base64.getDecoder().decode(rawImage)
            );

            // 调用人脸注册服务（registerFace方法会从token中获取用户ID）
            boolean success = faceRecognitionService.registerFace(userId, inputStream, request.getImageType());
            if (success) {
                Map<String, Object> resultMap = new HashMap<>();
                resultMap.put("message", "人脸认证成功");
                return AppResult.success(resultMap);
            } else {
                return AppResult.fail(ResultCodeEnum.FACE_VERIFICATION_FAILED);
            }
        } catch (Exception e) {
            log.error("人脸认证失败: {}", e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.FACE_VERIFICATION_FAILED);
        }
    }


    /**
     * 人脸登录（支持JSON格式）
     */
    @PostMapping("/login/json")
    @Operation(summary = "人脸登录（JSON格式）")
    public AppResult<Object> loginByFaceJson(@Validated @RequestBody FaceImageRequest request) {
        try {
            // 兼容 data URL 格式 (如 data:image/jpeg;base64,xxx) 和纯 Base64 格式
            String base64String = request.getFaceImage();
            if (base64String != null && base64String.contains(",")) {
                base64String = base64String.split(",")[1];
            }
            // 将BASE64字符串转换为InputStream
            java.io.ByteArrayInputStream inputStream = new java.io.ByteArrayInputStream(
                java.util.Base64.getDecoder().decode(base64String)
            );

            // 调用人脸登录服务
            Object response = faceRecognitionService.faceLogin(inputStream, request.getImageType());
            if (response != null) {
                return AppResult.success(response);
            } else {
                return AppResult.fail(ResultCodeEnum.FACE_RECOGNITION_FAILED);
            }
        } catch (Exception e) {
            log.error("人脸登录失败: {}", e.getMessage(), e);
            // 生产环境：返回错误信息，提示用户使用其他登录方式
            return AppResult.fail(ResultCodeEnum.FACE_RECOGNITION_FAILED);
        }
    }

    /**
     * 人脸对比认证（支持JSON格式）
     */
    @PostMapping("/verify/json")
    @Operation(summary = "人脸对比认证（JSON格式）")
    public AppResult<Object> verifyFaceJson(@Validated @RequestBody FaceImageRequest request) {
        try {
            // 获取当前登录用户ID
            Long userId = AppUserContext.getCurrentUserId();
            if (userId == null) {
                return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
            }

            // 处理BASE64字符串，移除前缀（如果有）
            // 兼容 data URL 格式 (如 data:image/jpeg;base64,xxx) 和纯 Base64 格式
            String base64String = request.getFaceImage();
            if (base64String != null && base64String.contains(",")) {
                base64String = base64String.split(",")[1];
            }
            // 将BASE64字符串转换为byte数组
            byte[] imageBytes = Base64.getDecoder().decode(base64String);

            // 调用人脸对比认证服务
            Map<String, Object> result = faceRecognitionService.verifyFace(userId, imageBytes);
            if ((boolean) result.get("success")) {
                return AppResult.success(result);
            } else {
                return AppResult.fail(ResultCodeEnum.FACE_VERIFICATION_FAILED.getCode(), result.get("error").toString());
            }
        } catch (Exception e) {
            log.error("人脸对比认证失败: {}", e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR.getCode(), "人脸对比认证失败");
        }
    }


}
