package com.dr.driver.service.dto;

import com.dr.driver.service.entity.DriverQualityScoreConfig;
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
