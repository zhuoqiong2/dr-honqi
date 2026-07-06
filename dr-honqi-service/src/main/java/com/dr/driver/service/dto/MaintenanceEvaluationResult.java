package com.dr.driver.service.dto;

import java.util.Map;
import lombok.Data;

/**
 * 维持评估结果
 */
@Data
public class MaintenanceEvaluationResult {
    private boolean isMaintained; // 是否维持职级
    private String status; // 状态描述
    private Map<String, String> conditionResults; // 各条件评估结果

}
