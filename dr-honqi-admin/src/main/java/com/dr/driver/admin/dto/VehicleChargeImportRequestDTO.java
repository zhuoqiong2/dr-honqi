package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

/**
 * 车辆充电记录导入请求DTO
 */
@Data
@Schema(description = "车辆充电记录导入请求")
public class VehicleChargeImportRequestDTO {

    @Schema(description = "Excel文件")
    private MultipartFile file;

    @Schema(description = "类型：1-充电，2-换电", example = "1")
    private Integer type = 1;
}