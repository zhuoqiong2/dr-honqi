package com.dr.driver.common.common.dto.request.app;

import lombok.Data;
import javax.validation.constraints.NotBlank;

@Data
public class FaceImageRequest {
    
    /**
     * BASE64编码的人脸图像数据
     */
    @NotBlank(message = "人脸图像数据不能为空")
    private String faceImage;
    
    /**
     * 图像类型，默认BASE64
     */
    private String imageType = "BASE64";
}
