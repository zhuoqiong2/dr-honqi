package com.dr.driver.common.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 分页参数
 */
@Data
@Schema(description = "分页参数")
public class PageLimit {

    @Schema(description = "当前页码，默认值为1")
    private Integer page = 1;

    @Schema(description = "每页条数，默认值为10")
    private Integer pageSize = 10;
}