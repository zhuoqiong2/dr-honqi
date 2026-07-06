package com.dr.driver.service.service;

import com.dr.driver.common.common.dto.response.app.DriverLevelBenefitResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelChargingBenefitResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelDetailResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelExchangeRateResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelOtherBenefitResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelPromotionConditionResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelPromotionProgressResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelRwbBenefitResponse;
import com.dr.driver.service.entity.DriverLevelConfig;

import java.util.List;
import java.util.Map;

/**
 * 司机等级服务
 */
public interface DriverLevelService {

    /**
     * 获取所有等级配置
     * @return 等级配置列表
     */
    List<DriverLevelConfig> getAllLevels();

    /**
     * 根据等级获取配置
     * @param level 等级层级
     * @return 等级配置
     */
    DriverLevelConfig getLevelByLevel(Integer level);

    /**
     * 获取等级详情（包含权益和晋升条件）
     * @param level 等级层级
     * @return 等级详情
     */
    DriverLevelDetailResponse getLevelDetail(Integer level);

    /**
     * 获取所有等级详情列表
     * @return 所有等级详情列表
     */
    List<DriverLevelDetailResponse> getAllLevelDetails();

    /**
     * 获取所有等级晋升条件列表
     * @return 等级晋升条件列表
     */
    List<DriverLevelPromotionConditionResponse> getAllPromotionConditions();

    /**
     * 获取所有等级晋升条件列表（从driver_level_promotion表）
     * @return 等级晋升条件列表
     */
    List<DriverLevelPromotionConditionResponse> getAllPromotionConditionsFromPromotion();

    /**
     * 获取所有等级权益列表
     * @return 等级权益列表
     */
    List<DriverLevelBenefitResponse> getAllLevelBenefits();

    /**
     * 获取所有等级RWB兑换汇率列表
     * @return 等级RWB兑换汇率列表
     */
    List<DriverLevelExchangeRateResponse> getAllExchangeRates();

    /**
     * 获取所有等级RWB权益列表
     * @return 等级RWB权益列表
     */
    List<DriverLevelRwbBenefitResponse> getAllRwbBenefits();

    /**
     * 获取所有等级充电权益列表
     * @return 等级充电权益列表
     */
    List<DriverLevelChargingBenefitResponse> getAllChargingBenefits();

    /**
     * 获取所有等级其他权益列表
     * @return 等级其他权益列表
     */
    List<DriverLevelOtherBenefitResponse> getAllOtherBenefits();

    /**
     * 验证是否满足晋升条件
     * @param driverId 司机ID
     * @param targetLevel 目标等级
     * @return 验证结果，包含是否满足各条件
     */
    Map<String, Object> validatePromotion(Long driverId, Integer targetLevel);

    /**
     * 获取用户晋升进度（从订单实时计算）
     * @param driverId 司机ID
     * @param targetLevel 目标等级
     * @return 晋升进度信息
     */
    DriverLevelPromotionProgressResponse getPromotionProgress(Long driverId, Integer targetLevel);

    boolean downgradeLevel(Long userId, Integer level);
}
