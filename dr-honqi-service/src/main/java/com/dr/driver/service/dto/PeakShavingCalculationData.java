package com.dr.driver.service.dto;

import lombok.Data;

/**
 * 离峰换电策略效益计算数据类
 * 用于封装离峰换电策略效益计算所需的各种数据
 */
@Data
public class PeakShavingCalculationData {
    // 规则ID，用于从数据库获取配置
    private Integer ruleId;
    
    // 换电站使用得分数据
    private int peakShavingScore; // 离峰策略得分

    private int normalScore; // 一般习惯得分
    
    // RWB产出数据
    private int annualBaseRwbOutput; // 年度基础RWB产出
}
