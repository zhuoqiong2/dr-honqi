package com.dr.driver.common.common.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 分页请求基类
 */
@Data
@Schema(description = "分页请求")
public class PageRequest {

    @Schema(description = "页码，默认1")
    private Integer page = 1;

    @Schema(description = "每页数量，默认10")
    private Integer pageSize = 10;
}