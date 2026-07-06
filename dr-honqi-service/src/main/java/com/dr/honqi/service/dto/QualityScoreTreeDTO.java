package com.dr.honqi.service.dto;

import com.dr.honqi.service.entity.DriverQualityScoreConfig;
import lombok.Data;

/**
 * 质素评分树形结构DTO
 */
@Data
public class QualityScoreTreeDTO {
    /**
     * 维度配置信息（包含扣分事项配置列表）
     */
    private DriverQualityScoreConfig dimensionConfig;
}

