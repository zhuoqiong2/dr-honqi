package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import com.dr.driver.service.entity.DriverRwaFaceComparisonRecord;

/**
 * RWA人脸比较记录DTO
 */
@Data
public class DriverRwaFaceComparisonRecordDTO {

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "车牌号")
    private String vid;

    @Schema(description = "抓拍摄像时间")
    private String captureTime;

    @Schema(description = "匹配状态")
    private Integer matchStatus;

    @Schema(description = "匹配状态文本")
    private String matchStatusText;

    @Schema(description = "匹配到的用户ID")
    private Long driverId;

    @Schema(description = "司机姓名")
    private String driverName;

    @Schema(description = "司机电话")
    private String driverPhone;

    @Schema(description = "相似度得分")
    private Double similarityScore;

    @Schema(description = "错误信息")
    private String errorMessage;

    @Schema(description = "创建时间")
    private String createTime;

    /**
     * 从实体转换为DTO
     */
    public static DriverRwaFaceComparisonRecordDTO fromEntity(DriverRwaFaceComparisonRecord record) {
        DriverRwaFaceComparisonRecordDTO dto = new DriverRwaFaceComparisonRecordDTO();
        dto.setId(record.getId());
        dto.setVid(record.getVid());
        dto.setCaptureTime(record.getCaptureTime() != null ? record.getCaptureTime().toString() : null);
        dto.setMatchStatus(record.getMatchStatus());
        dto.setMatchStatusText(record.getMatchStatusText());
        dto.setDriverId(record.getDriverId());
        
        if (record.getDriverUser() != null) {
            dto.setDriverName(record.getDriverUser().getRealName());
            dto.setDriverPhone(record.getDriverUser().getPhone());
        }
        
        dto.setSimilarityScore(record.getSimilarityScore());
        dto.setErrorMessage(record.getErrorMessage());
        dto.setCreateTime(record.getCreateTime() != null ? record.getCreateTime().toString() : null);
        
        return dto;
    }
}
