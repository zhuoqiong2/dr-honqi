package com.dr.driver.app.controller;

import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.common.dto.response.app.AchievementDataResponse;
import com.dr.driver.common.common.enums.AchievementCategoryEnum;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.service.entity.AchievementConfig;
import com.dr.driver.service.entity.AchievementProgress;
import com.dr.driver.service.service.AchievementConfigService;
import com.dr.driver.service.service.AchievementDataService;
import com.dr.driver.service.service.AchievementProgressService;
import com.dr.driver.service.service.AchievementRewardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/achievement")
@Tag(name = "成就管理")
@RequiredArgsConstructor
public class AppAchievementController {

    private final AchievementConfigService achievementConfigService;
    private final AchievementProgressService achievementProgressService;
    private final AchievementDataService achievementDataService;
    private final AchievementRewardService achievementRewardService;

    /**
     * 获取所有成就列表（含用户进度数据）
     *
     * 返回数据说明：
     * {
     *   "1": [  // 换电站类成就
     *     {
     *       "achievementCode": "SWAP_BEGINNER",  // 成就代码
     *       "achievementName": "换电新手",       // 成就名称
     *       "category": 1,                       // 分类：1-换电站 2-换电忠诚 3-里程 4-数码先锋
     *       "categoryName": "换电站",            // 分类名称
     *       "targetValue": 10,                   // 目标值（次数/天数/里程/百分比）
     *       "rwbReward": 50,                      // RWB奖励数量
     *       "calcType": "unlimited",              // 计算类型：unlimited-无限制累计, consecutive-连续N月, annual-全年, daily-按天累计
     *       "requiredMonths": 1,                // 连续月数要求（连续类成就需要满足的月数）
     *       "currentValue": 35,                  // 当前进度值（用户实际数据计算得出）
     *       "status": 0                          // 状态：0-进行中, 2-已领取
     *     }
     *   ],
     *   "2": [  // 换电忠诚类成就 ],
     *   "3": [  // 里程类成就 ],
     *   "4": [  // 数码先锋类成就 ]
     * }
     *
     * 前端计算进度：Math.min((currentValue / targetValue) * 100, 100)
     * 前端判断可领取：(currentValue >= targetValue && status != 2)
     */
    @GetMapping("/list")
    @Operation(summary = "获取成就列表（含用户数据）")
    public AppResult<Map<Integer, List<AchievementDataResponse>>> getAchievementList() {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        try {
            // 使用 AchievementDataService 获取数据（统一计算 currentValue）
            List<AchievementDataResponse> userDataList = achievementDataService.getAchievementData(userId);

            // 按分类分组
            Map<Integer, List<AchievementDataResponse>> result = new HashMap<>();
            if (userDataList != null && !userDataList.isEmpty()) {
                for (AchievementDataResponse data : userDataList) {
                    Integer category = data.getCategory();
                    if (!result.containsKey(category)) {
                        result.put(category, new ArrayList<>());
                    }
                    data.setCategoryName(getCategoryName(category));
                    result.get(category).add(data);
                }
            }

            log.info("获取成就列表成功，userId: {}", userId);
            return AppResult.success(result);
        } catch (Exception e) {
            log.error("获取成就列表失败，userId: {}, 错误: {}", userId, e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 领取成就奖励
     * @param achievementCode 成就代码
     */
    @PostMapping("/claim")
    @Operation(summary = "领取成就奖励")
    public AppResult<Map<String, Object>> claimReward(@RequestParam String achievementCode) {
        Long userId = AppUserContext.getCurrentUserId();
        if (userId == null) {
            log.warn("未找到当前用户信息");
            return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
        }

        try {
            // 获取成就配置
            AchievementConfig config = achievementConfigService.getByCode(achievementCode);
            if (config == null) {
                return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "成就配置不存在");
            }

            log.info("领取成就: driverId={}, achievementCode={}, rwbReward={}", userId, achievementCode, config.getRwbReward());

            // 获取当前成就进度数据
            AchievementDataResponse data = achievementDataService.getAchievementDataByCode(userId, achievementCode);

            // 检查是否达标（使用统一计算逻辑）
            boolean canClaim = achievementDataService.canClaimAchievement(userId, achievementCode);
            if (!canClaim) {
                return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "未达成成就领取条件");
            }

            // 检查是否已领取（防止重复领取）
            AchievementProgress progress = achievementProgressService.getByDriverIdAndCode(userId, achievementCode);
            if (progress != null && progress.getStatus() == 2) {
                return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "该成就奖励已领取");
            }

            // 创建或更新成就进度为已领取状态
            if (progress == null) {
                progress = new AchievementProgress();
                progress.setDriverId(userId);
                progress.setAchievementCode(achievementCode);
                progress.setCurrentValue(data != null ? data.getCurrentValue() : 0); // 使用实际当前值
                progress.setStatus(2); // 已领取
                progress.setClaimTime(LocalDateTime.now()); // 设置领取时间
                progress.setCreateTime(LocalDateTime.now());
                progress.setUpdateTime(LocalDateTime.now());
                achievementProgressService.save(progress);
            } else {
                progress.setCurrentValue(data != null ? data.getCurrentValue() : 0);
                achievementProgressService.markAsClaimed(userId, achievementCode);
            }

            // 发放RWB奖励
            boolean rewardGranted = achievementRewardService.grantAchievementReward(
                    userId, achievementCode, config.getRwbReward());
            if (!rewardGranted) {
                log.error("发放RWB奖励失败: userId={}, achievementCode={}, reward={}",
                        userId, achievementCode, config.getRwbReward());
                return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR, "发放奖励失败");
            }

            Map<String, Object> result = new HashMap<>();
            result.put("achievementCode", achievementCode);
            result.put("achievementName", config.getAchievementName());
            result.put("rwbReward", config.getRwbReward());

            log.info("用户领取成就奖励成功，userId: {}, achievementCode: {}, reward: {}", userId, achievementCode, config.getRwbReward());
            return AppResult.success(result, "领取成功");
        } catch (Exception e) {
            log.error("领取成就奖励失败，userId: {}, achievementCode: {}, 错误: {}", userId, achievementCode, e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 获取分类名称
     */
    private String getCategoryName(Integer category) {
        AchievementCategoryEnum anEnum = AchievementCategoryEnum.fromCode(category);
        return anEnum != null ? anEnum.getDesc() : String.valueOf(category);
    }
}
