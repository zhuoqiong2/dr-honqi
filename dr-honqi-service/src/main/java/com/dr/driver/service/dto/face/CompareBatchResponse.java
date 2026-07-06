package com.dr.driver.service.dto.face;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class CompareBatchResponse {
    private boolean success;
    private Result result;

    @Data
    public static class Result {
        private Integer best_index;
        private Boolean is_match;
        private Double best_score;
        private String confidence_level;
        private String mode;
        private List<Double> scores;
        private List<Boolean> matches;
        private Map<String, Object> details;
    }
}
