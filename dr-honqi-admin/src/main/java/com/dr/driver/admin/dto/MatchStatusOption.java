package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 匹配状态选项
 */
@Data
@Schema(description = "匹配状态选项")
public class MatchStatusOption {

    @Schema(description = "状态值")
    private Integer value;

    @Schema(description = "状态文本")
    private String label;

    public MatchStatusOption(Integer value, String label) {
        this.value = value;
        this.label = label;
    }

}

