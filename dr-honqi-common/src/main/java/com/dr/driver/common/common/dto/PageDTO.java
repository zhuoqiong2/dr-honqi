package com.dr.driver.common.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 分页基础DTO
 */
@Data
@Schema(description = "分页基础DTO")
public class PageDTO<T> {

    @Schema(description = "当前页码，默认值为1")
    private Integer page = 1;

    @Schema(description = "每页条数，默认值为10")
    private Integer pageSize = 10;

    @Schema(description = "总记录数")
    private Integer total;

    @Schema(description = "记录列表")
    private List<T> records;

    @Schema(description = "查询参数")
    private Object params;

}
