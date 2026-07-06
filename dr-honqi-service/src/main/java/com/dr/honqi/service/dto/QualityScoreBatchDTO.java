package com.dr.honqi.service.dto;

import com.dr.honqi.service.entity.DriverQualityScoreConfig;
import lombok.Data;

import java.util.List;

/**
 * 质素评分批量操作DTO
 */
@Data
public class QualityScoreBatchDTO {
    /**
     * 维度配置列表
     */
    private List<DriverQualityScoreConfig> dimensions;
}
