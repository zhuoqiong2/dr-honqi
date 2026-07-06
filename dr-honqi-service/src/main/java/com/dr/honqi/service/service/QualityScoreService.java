package com.dr.honqi.service.service;

import com.dr.honqi.service.dto.QualityScoreData;
import com.dr.honqi.service.dto.QualityScoreResult;

/**
 * 质素评分服务
 * 封装质素评分核心公式
 */
public interface QualityScoreService {

    /**
     * 计算质素评分
     *
     * @param scoreData 评分数据
     * @return 评分结果
     */
    QualityScoreResult calculateQualityScore(QualityScoreData scoreData,Long driverId);

    /**
     * 计算事故后调整的质素评分
     *
     * @param originalScoreData 原始评分数据
     * @param accidentDeduction 事故扣分
     * @return 调整后的评分结果
     */
    QualityScoreResult calculateAdjustedQualityScore(QualityScoreData originalScoreData, int accidentDeduction);

}
