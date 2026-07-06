package com.dr.driver.service.dto;

import java.util.Map;
import lombok.Data;

/**
 * 晋升评估结果
 */
@Data
public class PromotionEvaluationResult {
    private boolean isEligible; // 是否符合晋升条件
    private String status; // 状态描述
    private Map<String, String> conditionResults; // 各条件评估结果
    private String estimatedTime; // 预计达标时间

}
