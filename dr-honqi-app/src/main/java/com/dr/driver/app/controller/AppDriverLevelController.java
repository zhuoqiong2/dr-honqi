package com.dr.driver.app.controller;

import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.common.dto.request.app.PromoteLevelRequest;
import com.dr.driver.common.common.dto.response.app.DriverLevelBenefitResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelChargingBenefitResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelDetailResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelExchangeRateResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelOtherBenefitResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelPromotionConditionResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelPromotionProgressResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelRwbBenefitResponse;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.service.DriverLevelService;
import com.dr.driver.service.service.DriverUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;


import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 司机等级控制器
 */
@Slf4j
@RestController
@RequestMapping("/level")
@Tag(name = "等级信息")
@RequiredArgsConstructor
public class AppDriverLevelController {

    private final DriverLevelService driverLevelService;
    private final DriverUserService driverUserService;

    /**
     * 获取等级详情（包含权益和晋升条件）
     */
    @GetMapping("/getByLevelInfo")
    @Operation(summary = "获取等级详情（包含权益和晋升条件）")
    public AppResult<DriverLevelDetailResponse> getLevelDetail(@RequestParam(required = false) String levelStr) {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        Integer level = null;
        try {
            level = Integer.valueOf(levelStr);
        } catch (NumberFormatException e) {
            log.warn("等级参数格式错误: {}", levelStr);
            return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "等级参数格式错误");
        }
        try {
            DriverLevelDetailResponse levelDetail = driverLevelService.getLevelDetail(level);
            log.info("获取等级详情成功，userId: {}, 等级: {}", userId, level);
            return AppResult.success(levelDetail);
        } catch (Exception e) {
            log.error("获取等级详情失败，userId: {}, 等级: {}, 错误: {}", userId, level, e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 获取所有等级详情列表
     */
    @GetMapping("/getAllLevel")
    @Operation(summary = "获取所有等级详情列表")
    public AppResult<List<DriverLevelDetailResponse>> getAllLevelDetails() {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        try {
            List<DriverLevelDetailResponse> levelDetails = driverLevelService.getAllLevelDetails();
            log.info("获取所有等级详情列表成功，userId: {}", userId);
            return AppResult.success(levelDetails);
        } catch (Exception e) {
            log.error("获取所有等级详情列表失败，userId: {}, 错误: {}", userId, e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 获取所有等级晋升条件列表
     */
    @GetMapping("/promotionCondition")
    @Operation(summary = "获取等级晋升条件")
    public AppResult<List<DriverLevelPromotionConditionResponse>> getPromotionConditions() {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        try {
            List<DriverLevelPromotionConditionResponse> list = driverLevelService.getAllPromotionConditions();
            log.info("获取等级晋升条件成功，userId: {}", userId);
            return AppResult.success(list);
        } catch (Exception e) {
            log.error("获取等级晋升条件失败，userId: {}, 错误: {}", userId, e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 获取所有等级晋升/维持条件列表（从driver_level_promotion表）
     */
    @GetMapping("/promotionConditionV2")
    @Operation(summary = "获取等级晋升/维持条件列表")
    public AppResult<List<DriverLevelPromotionConditionResponse>> getPromotionConditionsV2() {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        try {
            List<DriverLevelPromotionConditionResponse> list = driverLevelService.getAllPromotionConditionsFromPromotion();
            log.info("获取等级晋升/维持条件列表成功，userId: {}", userId);
            return AppResult.success(list);
        } catch (Exception e) {
            log.error("获取等级晋升/维持条件列表失败，userId: {}, 错误: {}", userId, e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 获取用户晋升进度（实时从订单计算）
     */
    @GetMapping("/promotionProgress")
    @Operation(summary = "获取用户晋升进度")
    public AppResult<DriverLevelPromotionProgressResponse> getPromotionProgress(
            @RequestParam Integer targetLevel) {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        try {
            DriverLevelPromotionProgressResponse progress = driverLevelService.getPromotionProgress(userId, targetLevel);
            log.info("获取晋升进度成功，userId: {}, targetLevel: {}", userId, targetLevel);
            return AppResult.success(progress);
        } catch (Exception e) {
            log.error("获取晋升进度失败，userId: {}, 错误: {}", userId, e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 获取所有等级权益列表
     */
    @GetMapping("/levelBenefit")
    @Operation(summary = "获取等级权益")
    public AppResult<List<DriverLevelBenefitResponse>> getLevelBenefits() {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        try {
            List<DriverLevelBenefitResponse> list = driverLevelService.getAllLevelBenefits();
            log.info("获取等级权益成功，userId: {}", userId);
            return AppResult.success(list);
        } catch (Exception e) {
            log.error("获取等级权益失败，userId: {}, 错误: {}", userId, e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 获取所有等级RWB兑换汇率列表
     */
    @GetMapping("/exchangeRate")
    @Operation(summary = "获取等级RWB兑换汇率")
    public AppResult<List<DriverLevelExchangeRateResponse>> getExchangeRates() {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        try {
            List<DriverLevelExchangeRateResponse> list = driverLevelService.getAllExchangeRates();
            log.info("获取等级RWB兑换汇率成功，userId: {}", userId);
            return AppResult.success(list);
        } catch (Exception e) {
            log.error("获取等级RWB兑换汇率失败，userId: {}, 错误: {}", userId, e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 获取所有等级RWB权益列表
     */
    @GetMapping("/rwbBenefit")
    @Operation(summary = "获取等级RWB权益")
    public AppResult<List<DriverLevelRwbBenefitResponse>> getRwbBenefits() {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        try {
            List<DriverLevelRwbBenefitResponse> list = driverLevelService.getAllRwbBenefits();
            log.info("获取等级RWB权益成功，userId: {}", userId);
            return AppResult.success(list);
        } catch (Exception e) {
            log.error("获取等级RWB权益失败，userId: {}, 错误: {}", userId, e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 获取所有等级充电权益列表
     */
    @GetMapping("/chargingBenefit")
    @Operation(summary = "获取等级充电权益")
    public AppResult<List<DriverLevelChargingBenefitResponse>> getChargingBenefits() {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        try {
            List<DriverLevelChargingBenefitResponse> list = driverLevelService.getAllChargingBenefits();
            log.info("获取等级充电权益成功，userId: {}", userId);
            return AppResult.success(list);
        } catch (Exception e) {
            log.error("获取等级充电权益失败，userId: {}, 错误: {}", userId, e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 获取所有等级其他权益列表
     */
    @GetMapping("/otherBenefit")
    @Operation(summary = "获取等级其他权益")
    public AppResult<List<DriverLevelOtherBenefitResponse>> getOtherBenefits() {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        try {
            List<DriverLevelOtherBenefitResponse> list = driverLevelService.getAllOtherBenefits();
            log.info("获取等级其他权益成功，userId: {}", userId);
            return AppResult.success(list);
        } catch (Exception e) {
            log.error("获取等级其他权益失败，userId: {}, 错误: {}", userId, e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 晋升/降级 等级触发接口
     */
    @PostMapping("/promote")
    @Operation(summary = "调整等级(晋升/降级)")
    public AppResult<Map<String, Object>> promoteLevel(@Validated @RequestBody PromoteLevelRequest request) {
        Integer level = request.getTargetLevel();
        Integer targetType = request.getTargetType(); // 0-晋升，1-降级
        Long userId = AppUserContext.getCurrentUserId();

        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        try {
            Map<String, Object> resultData = new HashMap<>();

            // 获取当前用户旧等级
            DriverUser driver = driverUserService.getById(userId);
            Integer oldLevel = driver.getLevel();
            if (oldLevel == null) oldLevel = 1;

            // 1. 如果是降级 (targetType == 1)
            if (targetType != null && targetType == 1) {
                log.info("司机 {} 执行降级操作: {} -> {}", userId, oldLevel, level);
                // 降级通常不需要复杂校验，直接更新即可（也可以加简单的合法性校验）
                boolean updateSuccess = driverLevelService.downgradeLevel(userId, level);
                if (!updateSuccess) {
                    return AppResult.fail(ResultCodeEnum.LEVEL_PROMOTION_FAILED, "降级失败");
                }
                resultData.put("oldLevel", oldLevel);
                resultData.put("newLevel", level);
                return AppResult.success(resultData);
            } else { // 2. 如果是晋升 (targetType == 0 或 默认) - 走原有复杂逻辑
                // 验证是否满足晋升条件
                Map<String, Object> validationResult = driverLevelService.validatePromotion(userId, level);
                boolean canPromote = (boolean) validationResult.getOrDefault("success", false);

                if (!canPromote) {
                    String message = (String) validationResult.getOrDefault("message", "不满足晋升条件");
                    log.info("司机 {} 晋升到 {} 级失败: {}", userId, level, message);
                    return AppResult.fail(ResultCodeEnum.LEVEL_PROMOTION_FAILED, message);
                }

                // 满足条件，更新司机等级
                driver.setLevel(level);
                driverUserService.updateById(driver);

                // 返回成功结果
                validationResult.put("oldLevel", oldLevel);
                validationResult.put("newLevel", level);
                log.info("司机 {} 晋升等级成功: {} -> {}", userId, oldLevel, level);

                return AppResult.success(validationResult);
            }

        } catch (Exception e) {
            log.error("调整等级失败，userId: {}, level: {}, 错误: {}", userId, level, e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

}
