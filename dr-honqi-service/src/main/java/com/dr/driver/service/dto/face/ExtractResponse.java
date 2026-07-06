package com.dr.driver.service.dto.face;

import lombok.Data;
import java.util.List;

@Data
public class ExtractResponse {
    private boolean success;
    private List<Double> face_encoding;
    private Integer encoding_length;
    private String confidence_level;
    private String error;
}
