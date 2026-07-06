package com.dr.driver.service.dto.face;

import lombok.Data;
import java.util.Map;

@Data
public class CompareResponse {
    private boolean success;
    private Result result;

    @Data
    public static class Result {
        private Boolean is_match;
        private Double score;
        private String confidence_level;
        private String mode;
        private Map<String, Object> details;
    }
}
