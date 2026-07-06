package com.dr.driver.service.service;

import com.dr.driver.service.dto.EvaluationData;
import com.dr.driver.service.dto.PromotionEvaluationResult;
import com.dr.driver.service.dto.MaintenanceEvaluationResult;
import com.dr.driver.service.entity.DriverLevelConfig;

/**
 * 司机等级评估服务
 * 封装晋升评估核心公式
 */
public interface DriverLevelEvaluationService {

    /**
     * 晋升条件达标判定
     *
     * @param currentData 当前司机数据
     * @param levelConfig 等级配置
     * @return 评估结果
     */
    PromotionEvaluationResult evaluatePromotion(EvaluationData currentData, DriverLevelConfig levelConfig);

    /**
     * 职级维持判定（降级风险评估）
     *
     * @param currentData 当前司机数据
     * @param levelConfig 等级配置
     * @return 评估结果
     */
    MaintenanceEvaluationResult evaluateMaintenance(EvaluationData currentData, DriverLevelConfig levelConfig);

    /**
     * 计算预计达标时间
     *
     * @param currentData 当前司机数据
     * @param levelConfig 等级配置
     * @return 预计达标时间（月）
     */
    int calculateEstimatedMonths(EvaluationData currentData, DriverLevelConfig levelConfig);

}
